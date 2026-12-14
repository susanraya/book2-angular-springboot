// @ts-nocheck -- generated from the approved design under its plain-JavaScript contract; not hand-written TypeScript.

import { Component, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";

import { api } from "@/api/client";
import { setSessionToken } from "@/lib/api";
import { ScreenBase } from "@/lib/screen-base";
import { UI_KIT } from "@/lib/ui";
const template = `
<div class="flex min-h-screen flex-col"
     [style.background-color]="brand.backgroundColor"
     [style.color]="brand.primaryColor"
     [style.font-family]="brand.fontBody">

  <header class="w-full">
    <div class="mx-auto flex w-full max-w-5xl items-center justify-between" style="padding: 21px 16px;">
      <div class="flex items-center" style="gap: 12px;">
        <span aria-hidden="true" class="inline-flex h-10 w-10 items-center justify-center font-semibold"
              style="border-radius: 99px; font-size: 15px;"
              [style.background-color]="brand.primaryColor"
              [style.color]="brand.backgroundColor">b2</span>
        <span class="font-semibold" style="font-size: 16px;">book2 angular springboot</span>
      </div>
      <button uiButton variant="ghost" size="sm" type="button"
              class="h-11 rounded-full px-[21px] focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2"
              style="font-size: 15px;"
              (click)="navigate('sign-up')">Create account</button>
    </div>
  </header>

  <main class="flex flex-1 items-start justify-center" style="padding: 36px 16px;">
    <div class="w-full" style="max-width: 440px;">

      <div aria-hidden="true" class="flex items-end justify-center" style="gap: 7px; height: 64px;">
        @for (s of spines; track $index) {
          <span class="block"
                [style.width.px]="s.w"
                [style.height.px]="s.h"
                [style.background-color]="tint(s.t)"
                [style.border-radius]="'4px'"
                [style.transform-origin]="'bottom'"
                [style.transform]="entered() ? 'scaleY(1)' : 'scaleY(0.15)'"
                [style.opacity]="entered() ? 1 : 0"
                [style.transition]="motion('transform, opacity', 360)"
                [style.transition-delay]="($index * 40) + 'ms'"></span>
        }
      </div>
      <div class="w-full" style="height: 1px;" [style.background-color]="tint(0.14)"></div>

      <div class="text-center" style="margin-top: 21px;">
        <h1 class="font-semibold tracking-tight" style="font-size: 28px; line-height: 1.2;">Sign in to your shelves</h1>
        <p style="font-size: 16px; line-height: 1.5; margin-top: 7px;" [style.color]="brand.neutralColor">
          Your shelves and the books on them are visible only to your account.
        </p>
      </div>

      <div uiCard class="backdrop-blur-sm" style="margin-top: 21px; border-radius: 50px;"
           [style.background]="surface(0.75, 0.86)"
           [style.border]="'1px solid ' + tint(0.09)"
           [style.box-shadow]="shadow">
        <div uiCardContent class="p-[21px] sm:p-[35px]">

          @if (notice()) {
            <div class="flex items-start" role="status"
                 style="gap: 12px; border-radius: 36px; padding: 16px 16px 16px 21px; margin-bottom: 21px;"
                 [style.background-color]="tint(0.05)"
                 [style.border]="'1px solid ' + tint(0.09)">
              <ui-icon name="Clock" class="h-4 w-4 shrink-0" style="margin-top: 2px;" aria-hidden="true"></ui-icon>
              <p class="flex-1" style="font-size: 15px; line-height: 1.5; font-variant-numeric: tabular-nums;">
                Session timed out at 09:12 today after 30 minutes without activity. Sign in again to pick up where you left off.
              </p>
              <button type="button" aria-label="Dismiss session notice" (click)="notice.set(false)"
                      class="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-full focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2"
                      [style.transition]="motion('background-color', 200)"
                      [style.color]="brand.neutralColor">
                <ui-icon name="X" class="h-4 w-4" aria-hidden="true"></ui-icon>
              </button>
            </div>
          }

          @if (status() === 'signed-in') {
            <div role="status" class="text-center"
                 [style.opacity]="revealed() ? 1 : 0"
                 [style.transform]="revealed() ? 'none' : 'translateY(8px)'"
                 [style.transition]="motion('opacity, transform', 360)">
              <span class="mx-auto inline-flex h-12 w-12 items-center justify-center rounded-full"
                    [style.background-color]="brand.primaryColor" [style.color]="brand.backgroundColor">
                <ui-icon name="CheckCircle" class="h-5 w-5" aria-hidden="true"></ui-icon>
              </span>
              <h2 class="font-semibold" style="font-size: 16px; margin-top: 16px;">You are signed in</h2>
              <p style="font-size: 15px; line-height: 1.5; margin-top: 7px;" [style.color]="brand.neutralColor">
                Session started for {{ submittedEmail() }}. It ends after 30 minutes without activity, or as soon as you sign out.
              </p>
              <button uiButton type="button"
                      class="w-full font-semibold focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2"
                      style="height: 48px; border-radius: 99px; font-size: 16px; margin-top: 21px;"
                      [style.background-color]="brand.primaryColor"
                      [style.color]="brand.backgroundColor"
                      [style.transition]="motion('opacity, transform', 200)"
                      (click)="navigate('shelves')">Open my shelves</button>
            </div>
          } @else {
            <form (ngSubmit)="submit()" novalidate>

              @if (formError()) {
                <div role="alert" class="flex items-start"
                     style="gap: 12px; border-radius: 36px; padding: 16px 21px; margin-bottom: 21px;"
                     [style.background-color]="brand.primaryColor"
                     [style.color]="brand.backgroundColor"
                     [style.opacity]="revealed() ? 1 : 0"
                     [style.transform]="revealed() ? 'none' : 'translateY(-6px)'"
                     [style.transition]="motion('opacity, transform', 360)">
                  <ui-icon name="AlertCircle" class="h-4 w-4 shrink-0" style="margin-top: 2px;" aria-hidden="true"></ui-icon>
                  <p style="font-size: 15px; line-height: 1.5;">{{ formError() }}</p>
                </div>
              }

              <div class="flex flex-col" style="gap: 7px;">
                <label uiLabel for="email" class="font-medium" style="font-size: 15px;">Email</label>
                <input uiInput id="email" name="email" type="email" autocomplete="email" [(ngModel)]="email"
                       [disabled]="status() === 'checking'"
                       [attr.aria-invalid]="emailError() ? 'true' : null"
                       [attr.aria-describedby]="emailError() ? 'email-error' : null"
                       class="w-full outline-none focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2 disabled:opacity-60"
                       style="height: 48px; padding: 0 21px; border-radius: 99px; font-size: 16px;"
                       [style.background]="surface(0.9, 0.9)"
                       [style.border]="'1px solid ' + tint(emailError() ? 0.4 : 0.12)"
                       [style.color]="brand.primaryColor"
                       [style.transition]="motion('border-color', 200)">
                @if (emailError()) {
                  <p id="email-error" class="flex items-center" style="gap: 7px; font-size: 15px; padding-left: 16px;">
                    <ui-icon name="AlertCircle" class="h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>{{ emailError() }}
                  </p>
                }
              </div>

              <div class="flex flex-col" style="gap: 7px; margin-top: 16px;">
                <label uiLabel for="password" class="font-medium" style="font-size: 15px;">Password</label>
                <div class="relative">
                  <input uiInput id="password" name="password" [type]="showPassword() ? 'text' : 'password'"
                         autocomplete="current-password" [(ngModel)]="password"
                         [disabled]="status() === 'checking'"
                         [attr.aria-invalid]="passwordError() ? 'true' : null"
                         [attr.aria-describedby]="passwordError() ? 'password-error' : null"
                         class="w-full outline-none focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2 disabled:opacity-60"
                         style="height: 48px; padding: 0 84px 0 21px; border-radius: 99px; font-size: 16px;"
                         [style.background]="surface(0.9, 0.9)"
                         [style.border]="'1px solid ' + tint(passwordError() ? 0.4 : 0.12)"
                         [style.color]="brand.primaryColor"
                         [style.transition]="motion('border-color', 200)">
                  <button type="button" (click)="showPassword.set(!showPassword())"
                          [disabled]="status() === 'checking'"
                          [attr.aria-pressed]="showPassword()"
                          class="absolute inline-flex h-11 items-center justify-center rounded-full px-[16px] focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2 disabled:opacity-60"
                          style="right: 7px; top: 50%; transform: translateY(-50%); font-size: 15px;"
                          [style.color]="brand.neutralColor">{{ showPassword() ? 'Hide' : 'Show' }}</button>
                </div>
                @if (passwordError()) {
                  <p id="password-error" class="flex items-center" style="gap: 7px; font-size: 15px; padding-left: 16px;">
                    <ui-icon name="AlertCircle" class="h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>{{ passwordError() }}
                  </p>
                }
              </div>

              <button uiButton type="submit" [disabled]="status() === 'checking'"
                      class="flex w-full items-center justify-center font-semibold focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2 hover:opacity-90 active:scale-[0.99] disabled:opacity-70"
                      style="gap: 12px; height: 48px; border-radius: 99px; font-size: 16px; margin-top: 21px;"
                      [style.background-color]="brand.primaryColor"
                      [style.color]="brand.backgroundColor"
                      [style.transition]="motion('opacity, transform', 200)">
                @if (status() === 'checking') {
                  <span class="flex items-center" style="gap: 7px;" aria-hidden="true">
                    <span class="block h-1.5 w-1.5 animate-pulse rounded-full" [style.background-color]="brand.backgroundColor"></span>
                    <span class="block h-1.5 w-1.5 animate-pulse rounded-full" style="animation-delay: 150ms;" [style.background-color]="brand.backgroundColor"></span>
                    <span class="block h-1.5 w-1.5 animate-pulse rounded-full" style="animation-delay: 300ms;" [style.background-color]="brand.backgroundColor"></span>
                  </span>
                  <span>Checking your details</span>
                } @else {
                  <span>Sign in</span>
                }
              </button>

              <p style="font-size: 15px; line-height: 1.5; margin-top: 16px;" [style.color]="brand.neutralColor">
                A session stays open for 30 minutes of inactivity, then asks for your password again.
              </p>
            </form>

            <hr uiSeparator style="margin: 21px 0;" [style.border-color]="tint(0.1)">

            <div class="flex flex-wrap items-center justify-center" style="gap: 12px;">
              <span style="font-size: 15px;" [style.color]="brand.neutralColor">First time here?</span>
              <button uiButton variant="secondary" type="button"
                      class="rounded-full focus-visible:ring-2 focus-visible:ring-current focus-visible:ring-offset-2"
                      style="height: 44px; padding: 0 21px; font-size: 15px;"
                      [style.background]="surface(0.95, 0.9)"
                      [style.border]="'1px solid ' + tint(0.14)"
                      [style.color]="brand.primaryColor"
                      (click)="navigate('sign-up')">Create account</button>
            </div>
          }
        </div>
      </div>
    </div>
  </main>

  <footer class="w-full" style="padding: 21px 16px 36px;">
    <p class="mx-auto max-w-5xl text-center" style="font-size: 15px; line-height: 1.5;" [style.color]="brand.neutralColor">
      book2 angular springboot is free to use. No payments, no uploads, no email beyond your sign-in address.
    </p>
  </footer>
</div>
`;

@Component({
  selector: "app-sign-in-screen",
  imports: [...UI_KIT, FormsModule],
  template,
})
export default class Screen extends ScreenBase {
  reduced =
    typeof window !== "undefined" &&
    !!window.matchMedia &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  email = signal("susan.raya@quorq.ai");
  password = signal("");
  showPassword = signal(false);
  emailError = signal("");
  passwordError = signal("");
  formError = signal("");
  status = signal("idle");
  notice = signal(true);
  submittedEmail = signal("");
  revealed = signal(false);
  entered = signal(this.reduced);

  ease = "cubic-bezier(0.2, 0.75, 0.2, 1)";
  shadow = "rgba(0, 0, 0, 0.05) 0px 1px 2px 0px, rgba(255, 255, 255, 0.35) 0px 1px 0px 0px inset";

  spines = [
    { h: 34, w: 9, t: 0.1 },
    { h: 52, w: 12, t: 0.18 },
    { h: 44, w: 8, t: 0.24 },
    { h: 62, w: 14, t: 0.12 },
    { h: 40, w: 10, t: 0.3 },
    { h: 50, w: 9, t: 0.15 },
    { h: 30, w: 12, t: 0.22 },
  ];

  boot = (() => {
    if (!this.reduced) {
      setTimeout(() => this.entered.set(true), 40);
    }
    return true;
  })();

  parse(hex) {
    const raw = String(hex || "#171717").replace("#", "");
    const full = raw.length === 3 ? raw[0] + raw[0] + raw[1] + raw[1] + raw[2] + raw[2] : raw;
    const n = parseInt(full, 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }

  tint(alpha) {
    const c = this.parse(this.brand.primaryColor);
    return "rgba(" + c[0] + ", " + c[1] + ", " + c[2] + ", " + alpha + ")";
  }

  surface(mix, alpha) {
    const c = this.parse(this.brand.backgroundColor);
    const r = Math.round(c[0] + (255 - c[0]) * mix);
    const g = Math.round(c[1] + (255 - c[1]) * mix);
    const b = Math.round(c[2] + (255 - c[2]) * mix);
    return "rgba(" + r + ", " + g + ", " + b + ", " + alpha + ")";
  }

  motion(props, ms) {
    if (this.reduced) return "none";
    return props
      .split(", ")
      .map((p) => p + " " + ms + "ms " + this.ease)
      .join(", ");
  }

  reveal() {
    if (this.reduced) {
      this.revealed.set(true);
      return;
    }
    this.revealed.set(false);
    setTimeout(() => this.revealed.set(true), 20);
  }

  focusField(id) {
    if (typeof document === "undefined") return;
    const el = document.getElementById(id);
    if (el && el.focus) el.focus();
  }

  async submit() {
    if (this.status() === "checking") return;

    const address = (this.email() || "").trim();
    const secret = this.password() || "";
    let valid = true;

    this.formError.set("");

    if (!address) {
      this.emailError.set("Enter the email you signed up with.");
      valid = false;
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(address)) {
      this.emailError.set("That is not a complete email address. Check for a typo.");
      valid = false;
    } else {
      this.emailError.set("");
    }

    if (!secret) {
      this.passwordError.set("Enter your password.");
      valid = false;
    } else {
      this.passwordError.set("");
    }

    if (!valid) {
      this.focusField(this.emailError() ? "email" : "password");
      return;
    }

    this.status.set("checking");

    const { data, error } = await api.POST("/api/auth/sign-in", {
      body: { email: address, password: secret },
    });

    if (error) {
      this.status.set("idle");
      this.formError.set(
        "That email and password do not match an account. Check both and try again.",
      );
      this.reveal();
      this.focusField("email");
      return;
    }

    setSessionToken(data.token);
    this.submittedEmail.set(address);
    this.notice.set(false);
    this.status.set("signed-in");
    this.reveal();
  }
}
