import { TestBed } from "@angular/core/testing";
import { Router, provideRouter } from "@angular/router";

import { api } from "@/api/client";
import { getSessionToken, setSessionToken } from "@/lib/api";

import { AppComponent, routes } from "./app.component";

describe("App", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    window.localStorage.clear();
  });

  it("renders a screen inside the app shell and shows its menu", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "GET").mockResolvedValue({
      data: { email: "reader@example.com" },
      error: undefined,
      response: new Response(null, { status: 200 }),
    } as never);

    TestBed.configureTestingModule({ imports: [AppComponent], providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(AppComponent);
    await TestBed.inject(Router).navigateByUrl("/shelves");
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain("My shelves");
  });

  it("[AC-008] redirects to sign-in when there is no valid session", async () => {
    TestBed.configureTestingModule({ imports: [AppComponent], providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    await router.navigateByUrl("/shelves");
    await fixture.whenStable();
    expect(router.url).toBe("/sign-in");
    expect(fixture.nativeElement.textContent).not.toContain("My shelves");
  });

  it("[AC-008] directs to sign-in and shows no shelf or book data when the stored session is stale", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "GET").mockResolvedValue({
      data: undefined,
      error: { code: "UNAUTHORIZED", message: "The session is no longer valid." },
      response: new Response(null, { status: 401 }),
    } as never);

    TestBed.configureTestingModule({ imports: [AppComponent], providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    await router.navigateByUrl("/shelves");
    await fixture.whenStable();

    expect(api.GET).toHaveBeenCalledWith("/api/me");
    expect(router.url).toBe("/sign-in");
    expect(getSessionToken()).toBeNull();
    expect(fixture.nativeElement.textContent).not.toContain("My shelves");
  });
});
