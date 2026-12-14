import { TestBed } from "@angular/core/testing";
import { Router, provideRouter } from "@angular/router";

import { api } from "@/api/client";
import { getSessionToken, setSessionToken } from "@/lib/api";

import Screen from "./shelves.component";

async function setup() {
  TestBed.configureTestingModule({
    imports: [Screen],
    providers: [provideRouter([{ path: "sign-in", component: class SignInStub {} }])],
  });
  const fixture = TestBed.createComponent(Screen);
  fixture.detectChanges();
  await fixture.whenStable();
  return fixture;
}

describe("my shelves screen", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    window.localStorage.clear();
  });

  it("[AC-006] signs out, ends the session and returns to the sign-in page", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "POST").mockResolvedValue({
      data: {},
      error: undefined,
      response: new Response(null, { status: 200 }),
    } as never);

    const fixture = await setup();
    const button: HTMLButtonElement = fixture.nativeElement.querySelector(
      '[data-testid="sign-out-btn"], header button',
    );
    button.click();
    await fixture.whenStable();

    expect(api.POST).toHaveBeenCalledWith("/api/auth/sign-out");
    expect(getSessionToken()).toBeNull();
    expect(TestBed.inject(Router).url).toBe("/sign-in");
  });

  it("[AC-006] ends the local session and returns to sign-in even if the sign-out call fails", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "POST").mockResolvedValue({
      data: undefined,
      error: { code: "UNAUTHORIZED", message: "The session is no longer valid." },
      response: new Response(null, { status: 401 }),
    } as never);

    const fixture = await setup();
    await (fixture.componentInstance as InstanceType<typeof Screen>).signOut();
    await fixture.whenStable();

    expect(getSessionToken()).toBeNull();
    expect(TestBed.inject(Router).url).toBe("/sign-in");
  });
});
