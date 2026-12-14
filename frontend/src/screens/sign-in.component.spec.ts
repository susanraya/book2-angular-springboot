import { TestBed } from "@angular/core/testing";
import { provideRouter } from "@angular/router";

import { api } from "@/api/client";
import { getSessionToken } from "@/lib/api";

import Screen from "./sign-in.component";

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

describe("sign-in screen", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    window.localStorage.clear();
  });

  it("[AC-004] signs in, stores the session token and shows the signed-in state", async () => {
    const token = crypto.randomUUID();
    vi.spyOn(api, "POST").mockResolvedValue({
      data: { token },
      error: undefined,
      response: new Response(null, { status: 200 }),
    } as never);

    const fixture = await setup();
    const email = `reader-${crypto.randomUUID()}@example.com`;
    await fill(fixture, email, "a-strong-password");
    await submitForm(fixture);

    expect(api.POST).toHaveBeenCalledWith("/api/auth/sign-in", {
      body: { email, password: "a-strong-password" },
    });
    expect(getSessionToken()).toBe(token);
    expect(fixture.nativeElement.textContent).toContain("You are signed in");
    expect(fixture.nativeElement.textContent).toContain(email);
  });

  it("[AC-005] reports invalid credentials without saying which field was wrong", async () => {
    vi.spyOn(api, "POST").mockResolvedValue({
      data: undefined,
      error: {
        code: "INVALID_CREDENTIALS",
        message: "The email or password does not match a registered account.",
      },
      response: new Response(null, { status: 401 }),
    } as never);

    const fixture = await setup();
    await fill(fixture, "reader@example.com", "wrong-password");
    await submitForm(fixture);

    expect(fixture.nativeElement.textContent).toContain(
      "That email and password do not match an account. Check both and try again.",
    );
    expect(fixture.nativeElement.textContent).not.toContain("You are signed in");
    expect(getSessionToken()).toBeNull();
  });

  it("[AC-005] reports an invalid email format without calling the API", async () => {
    const postSpy = vi.spyOn(api, "POST");

    const fixture = await setup();
    await fill(fixture, "not-an-email", "a-strong-password");
    await submitForm(fixture);

    expect(postSpy).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain(
      "That is not a complete email address. Check for a typo.",
    );
  });

  it("[AC-005] reports a missing password without calling the API", async () => {
    const postSpy = vi.spyOn(api, "POST");

    const fixture = await setup();
    await fill(fixture, "reader@example.com", "");
    await submitForm(fixture);

    expect(postSpy).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain("Enter your password.");
  });
});
