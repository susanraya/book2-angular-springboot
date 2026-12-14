import { TestBed } from "@angular/core/testing";
import { Router, provideRouter } from "@angular/router";

import { setSessionToken } from "@/lib/api";

import { AppComponent, routes } from "./app.component";

describe("App", () => {
  afterEach(() => {
    window.localStorage.clear();
  });

  it("renders a screen inside the app shell and shows its menu", async () => {
    setSessionToken(crypto.randomUUID());
    TestBed.configureTestingModule({ imports: [AppComponent], providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(AppComponent);
    await TestBed.inject(Router).navigateByUrl("/shelves");
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain("My shelves");
  });

  it("[AC-007] redirects to sign-in when there is no valid session", async () => {
    TestBed.configureTestingModule({ imports: [AppComponent], providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(AppComponent);
    const router = TestBed.inject(Router);
    await router.navigateByUrl("/shelves");
    await fixture.whenStable();
    expect(router.url).toBe("/sign-in");
  });
});
