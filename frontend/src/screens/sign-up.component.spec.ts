import { TestBed } from "@angular/core/testing";
import { provideRouter } from "@angular/router";

import { api } from "@/api/client";

import Screen from "./sign-up.component";

async function setup() {
  TestBed.configureTestingModule({
    imports: [Screen],
    providers: [provideRouter([])],
  });
  const fixture = TestBed.createComponent(Screen);
  fixture.detectChanges();
  await fixture.whenStable();
  return fixture;
}

async function fill(fixture: Awaited<ReturnType<typeof setup>>, email: string, password: string) {
  const emailInput: HTMLInputElement = fixture.nativeElement.querySelector("#email");
  const passwordInput: HTMLInputElement = fixture.nativeElement.querySelector("#password");
  emailInput.value = email;
  emailInput.dispatchEvent(new Event("input", { bubbles: true }));
  passwordInput.value = password;
  passwordInput.dispatchEvent(new Event("input", { bubbles: true }));
  await fixture.whenStable();
}

async function submitForm(fixture: Awaited<ReturnType<typeof setup>>) {
  const form: HTMLFormElement = fixture.nativeElement.querySelector("form");
  form.dispatchEvent(new Event("submit", { bubbles: true, cancelable: true }));
  await fixture.whenStable();
}

describe("sign-up screen", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("[AC-001] creates the account and shows the registered email on success", async () => {
    vi.spyOn(api, "POST").mockResolvedValue({
      data: { id: 1, email: "new.reader@example.com" },
      error: undefined,
      response: new Response(null, { status: 201 }),
    } as never);

    const fixture = await setup();
    const email = `new.reader-${crypto.randomUUID()}@example.com`;
    await fill(fixture, email, "a-strong-password");
    await submitForm(fixture);

    expect(api.POST).toHaveBeenCalledWith("/api/auth/sign-up", {
      body: { email, password: "a-strong-password" },
    });
    expect(fixture.nativeElement.textContent).toContain("Account created");
    expect(fixture.nativeElement.textContent).toContain(email);
  });

  it("[AC-002] tells the visitor the email is already in use", async () => {
    vi.spyOn(api, "POST").mockResolvedValue({
      data: undefined,
      error: {
        code: "EMAIL_ALREADY_IN_USE",
        message: "This email is already registered to an account.",
      },
      response: new Response(null, { status: 409 }),
    } as never);

    const fixture = await setup();
    await fill(fixture, "taken@example.com", "a-strong-password");
    await submitForm(fixture);

    expect(fixture.nativeElement.textContent).toContain("That email is already in use.");
    expect(fixture.nativeElement.textContent).not.toContain("Account created");
  });

  it("[AC-003] reports an invalid email format without calling the API", async () => {
    const postSpy = vi.spyOn(api, "POST");

    const fixture = await setup();
    await fill(fixture, "not-an-email", "a-strong-password");
    await submitForm(fixture);

    expect(postSpy).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain(
      "That is not a valid email address. Check the @ sign and the domain.",
    );
  });

  it("[AC-003] reports a missing password without calling the API", async () => {
    const postSpy = vi.spyOn(api, "POST");

    const fixture = await setup();
    await fill(fixture, "reader@example.com", "");
    await submitForm(fixture);

    expect(postSpy).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain("Choose a password for this account.");
  });

  it("[AC-003] surfaces the server's validation message for rejected input", async () => {
    vi.spyOn(api, "POST").mockResolvedValue({
      data: undefined,
      error: {
        code: "VALIDATION_ERROR",
        message: "The request contains invalid or missing input.",
      },
      response: new Response(null, { status: 400 }),
    } as never);

    const fixture = await setup();
    await fill(fixture, "reader@example.com", "a-strong-password");
    await submitForm(fixture);

    expect(fixture.nativeElement.textContent).toContain(
      "The request contains invalid or missing input.",
    );
  });
});
