// @ts-nocheck -- generated from the approved design under its plain-JavaScript contract; not hand-written TypeScript.
/* eslint-disable @typescript-eslint/no-unused-vars */
import { Component, signal, effect } from "@angular/core";
import { FormsModule } from "@angular/forms";

import { ScreenBase } from "@/lib/screen-base";
import { UI_KIT } from "@/lib/ui";
const template = `
<style>
  .b2-root {
    --hair: color-mix(in srgb, var(--fg) 12%, transparent);
    --hair-strong: color-mix(in srgb, var(--fg) 42%, transparent);
    --glass: rgba(255, 255, 255, 0.62);
    --glass-2: rgba(255, 255, 255, 0.4);
    --lift: rgba(0, 0, 0, 0.05) 0px 1px 2px 0px, rgba(255, 255, 255, 0.35) 0px 1px 0px 0px inset, rgba(109, 108, 103, 0.15) 0px -18px 28px -24px inset;
  }
  .b2-focus:focus-visible { outline: 2px solid var(--fg); outline-offset: 2px; }
  .b2-t { transition: background-color 200ms cubic-bezier(0.2,0.75,0.2,1), border-color 200ms cubic-bezier(0.2,0.75,0.2,1), opacity 200ms cubic-bezier(0.2,0.75,0.2,1), transform 200ms cubic-bezier(0.2,0.75,0.2,1); }
  .b2-rise { animation: b2-rise 360ms cubic-bezier(0.2,0.75,0.2,1) both; }
  @keyframes b2-rise { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
  .b2-spine { transform-origin: bottom center; animation: b2-spine 360ms cubic-bezier(0.2,0.75,0.2,1) both; }
  @keyframes b2-spine { from { opacity: 0; transform: scaleY(0.15); } to { opacity: 1; transform: scaleY(1); } }
  @media (prefers-reduced-motion: reduce) {
    .b2-rise, .b2-spine { animation: none !important; }
    .b2-t { transition: none !important; }
  }
</style>

<div class="b2-root min-h-screen w-full"
     [style.--fg]="brand.primaryColor"
     [style.--muted]="brand.neutralColor"
     [style.--bg]="brand.backgroundColor"
     [style.background-color]="brand.backgroundColor"
     [style.color]="brand.primaryColor"
     [style.font-family]="brand.fontBody">

  <header class="w-full border-b" style="border-color: var(--hair)">
    <div class="mx-auto flex max-w-[960px] flex-wrap items-center justify-between gap-[12px] px-[21px] py-[16px]">
      <p class="text-[16px] font-semibold tracking-tight">book2 angular springboot</p>
      <div class="flex items-center gap-[12px]">
        <span class="hidden text-[15px] sm:inline" style="color: var(--muted)">Already have an account?</span>
        <button uiButton variant="secondary" type="button"
                class="b2-focus b2-t h-11 px-[21px] text-[15px] font-medium"
                style="border-radius: 99px; background: var(--glass); border: 1px solid var(--hair); color: var(--fg)"
                (click)="navigate('sign-in')">Sign in</button>
      </div>
    </div>
  </header>

  <main class="mx-auto w-full max-w-[560px] px-[21px] pb-[36px] pt-[35px]">

    <h1 class="text-[36px] font-semibold leading-tight tracking-tight">Create your account</h1>
    <p class="mt-[12px] text-[16px] leading-relaxed" style="color: var(--muted)">
      One account holds every shelf you make. Free to use, with no card and no marketing email.
    </p>

    <section class="mt-[21px] p-[36px]"
             style="border-radius: 99px; background: var(--glass); border: 1px solid var(--hair); box-shadow: var(--lift); backdrop-filter: blur(14px)">

      <div class="flex h-[48px] items-end gap-[7px] border-b pb-[7px]" style="border-color: var(--hair-strong)" aria-hidden="true">
        @for (s of spines; track s.id) {
          <span class="b2-spine block w-[6px]"
                [style.height.px]="s.h"
                [style.animation-delay.ms]="s.d"
                [style.opacity]="s.o"
                [style.border-radius]="'99px'"
                [style.background-color]="brand.accentColor"></span>
        }
      </div>

      @if (created()) {
        <div class="b2-rise mt-[21px]">
          <span class="inline-flex h-11 items-center gap-[7px] px-[16px] text-[15px] font-medium"
                style="border-radius: 99px; background: var(--glass-2); border: 1px solid var(--hair-strong)">
            <ui-icon name="CheckCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>
            Account created
          </span>
          <h2 class="mt-[16px] text-[16px] font-semibold">Your shelves are waiting</h2>
          <p class="mt-[7px] text-[16px] leading-relaxed" style="color: var(--muted)">
            We registered <span class="font-medium" style="color: var(--fg); font-variant-numeric: tabular-nums">{{ createdEmail() }}</span>.
            Sign in to make your first shelf, then add a book with its title and author.
          </p>
          <button uiButton type="button"
                  class="b2-focus b2-t mt-[21px] flex h-12 w-full items-center justify-center gap-[7px] text-[16px] font-medium"
                  style="border-radius: 99px; box-shadow: var(--lift)"
                  [style.background-color]="brand.primaryColor"
                  [style.color]="brand.backgroundColor"
                  (click)="navigate('sign-in')">
            Sign in
            <ui-icon name="ArrowRight" class="h-4 w-4" aria-hidden="true"></ui-icon>
          </button>
          <button uiButton variant="ghost" type="button"
                  class="b2-focus b2-t mt-[12px] h-11 w-full text-[15px]"
                  style="border-radius: 99px; color: var(--muted)"
                  (click)="startOver()">Register another email</button>
        </div>
      } @else {
        <form class="mt-[21px]" novalidate (ngSubmit)="submit()">

          @if (formError()) {
            <div class="b2-rise mb-[16px] flex gap-[12px] p-[16px]"
                 style="border-radius: 50px; border: 1px solid var(--hair-strong); background: var(--glass-2)"
                 role="alert">
              <ui-icon name="AlertCircle" class="mt-[2px] h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>
              <p class="text-[15px] leading-relaxed">{{ formError() }}</p>
            </div>
          }

          <div>
            <label uiLabel for="email" class="block text-[15px] font-medium">Email address</label>
            <p id="email-hint" class="mt-[7px] text-[15px]" style="color: var(--muted)">This is what you will sign in with.</p>
            <input uiInput id="email" name="email" type="email" autocomplete="email" [(ngModel)]="email"
                   [disabled]="submitting()"
                   class="b2-focus b2-t mt-[7px] h-12 w-full px-[21px] text-[16px]"
                   style="border-radius: 99px; background: rgba(255,255,255,0.78); color: var(--fg)"
                   [style.border]="emailError() ? '1px solid var(--hair-strong)' : '1px solid var(--hair)'"
                   [attr.aria-invalid]="emailError() ? 'true' : null"
                   [attr.aria-describedby]="emailError() ? 'email-error' : 'email-hint'">
            @if (emailError()) {
              <p id="email-error" class="b2-rise mt-[7px] flex items-start gap-[7px] text-[15px] font-medium">
                <ui-icon name="AlertCircle" class="mt-[2px] h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>
                <span>
                  {{ emailError() }}
                  @if (emailTaken()) {
                    <button type="button" class="b2-focus ml-[7px] font-medium underline underline-offset-4"
                            style="border-radius: 4px" (click)="navigate('sign-in')">Sign in instead</button>
                  }
                </span>
              </p>
            }
          </div>

          <div class="mt-[21px]">
            <label uiLabel for="password" class="block text-[15px] font-medium">Password</label>
            <p id="password-hint" class="mt-[7px] text-[15px]" style="color: var(--muted)">At least 10 characters. Stored only as a hash.</p>
            <div class="relative mt-[7px]">
              <input uiInput id="password" name="password" autocomplete="new-password"
                     [type]="showPassword() ? 'text' : 'password'" [(ngModel)]="password"
                     [disabled]="submitting()"
                     class="b2-focus b2-t h-12 w-full py-0 pl-[21px] pr-[88px] text-[16px]"
                     style="border-radius: 99px; background: rgba(255,255,255,0.78); color: var(--fg)"
                     [style.border]="passwordError() ? '1px solid var(--hair-strong)' : '1px solid var(--hair)'"
                     [attr.aria-invalid]="passwordError() ? 'true' : null"
                     [attr.aria-describedby]="passwordError() ? 'password-error' : 'password-hint'">
              <button type="button"
                      class="b2-focus b2-t absolute right-[4px] top-[2px] h-11 px-[16px] text-[15px] font-medium"
                      style="border-radius: 99px; color: var(--muted)"
                      [attr.aria-pressed]="showPassword()"
                      (click)="showPassword.set(!showPassword())">{{ showPassword() ? 'Hide' : 'Show' }}</button>
            </div>
            @if (passwordError()) {
              <p id="password-error" class="b2-rise mt-[7px] flex items-start gap-[7px] text-[15px] font-medium">
                <ui-icon name="AlertCircle" class="mt-[2px] h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>
                <span>{{ passwordError() }}</span>
              </p>
            }
          </div>

          <button uiButton type="submit"
                  class="b2-focus b2-t mt-[36px] flex h-12 w-full items-center justify-center gap-[7px] text-[16px] font-medium"
                  style="border-radius: 99px; box-shadow: var(--lift)"
                  [style.background-color]="brand.primaryColor"
                  [style.color]="brand.backgroundColor"
                  [style.opacity]="submitting() ? '0.62' : '1'"
                  [style.cursor]="submitting() ? 'not-allowed' : 'pointer'"
                  [disabled]="submitting()"
                  [attr.aria-busy]="submitting() ? 'true' : null">
            @if (submitting()) {
              <span class="block h-[10px] w-[10px] animate-pulse" style="border-radius: 99px" [style.background-color]="brand.backgroundColor" aria-hidden="true"></span>
              <span>Creating account</span>
            } @else {
              <span>Create account</span>
            }
          </button>

          <p class="mt-[12px] text-[15px] leading-relaxed" style="color: var(--muted)" aria-live="polite">
            @if (submitting()) {
              Checking whether that email is already registered.
            } @else {
              Both fields are required. We check the email is free before the account is made.
            }
          </p>
        </form>
      }
    </section>

    <h2 class="mt-[36px] text-[15px] font-semibold">What an account gives you</h2>
    <ul class="mt-[12px] space-y-[12px]">
      @for (f of features; track f.id) {
        <li class="flex items-start gap-[12px] text-[16px] leading-relaxed" style="color: var(--muted)">
          <span class="mt-[2px] flex h-[20px] w-[20px] shrink-0 items-center justify-center"
                style="border-radius: 99px; border: 1px solid var(--hair-strong)">
            <ui-icon name="Check" class="h-3 w-3" aria-hidden="true"></ui-icon>
          </span>
          <span>{{ f.text }}</span>
        </li>
      }
    </ul>
  </main>

  <footer class="mx-auto w-full max-w-[560px] border-t px-[21px] py-[35px]" style="border-color: var(--hair)">
    <p class="text-[15px] leading-relaxed" style="color: var(--muted)">
      Shelves and books stay private to the account that made them. book2 angular springboot takes no card details and sends no marketing email.
    </p>
  </footer>
</div>
`;

@Component({
  selector: "app-sign-up-screen",
  imports: [...UI_KIT, FormsModule],
  template,
})
export default class Screen extends ScreenBase {
  email = signal('');
  password = signal('');
  showPassword = signal(false);
  submitting = signal(false);
  created = signal(false);
  createdEmail = signal('');
  emailError = signal('');
  emailTaken = signal(false);
  passwordError = signal('');
  formError = signal('');
  attempts = signal(0);

  registered = [
    'mara.lindqvist@novamail.se',
    'tobias.hall@kestrelbooks.co.uk',
    'june.okafor@inboxly.com'
  ];

  spines = [
    { id: 's1', h: 26, o: 0.9, d: 0 },
    { id: 's2', h: 38, o: 0.75, d: 60 },
    { id: 's3', h: 20, o: 0.55, d: 120 },
    { id: 's4', h: 33, o: 0.85, d: 180 },
    { id: 's5', h: 42, o: 0.65, d: 240 },
    { id: 's6', h: 16, o: 0.4, d: 300 }
  ];

  features = [
    { id: 'f1', text: 'Shelves you name yourself, up to 100 characters, with no two of the same name.' },
    { id: 'f2', text: 'Up to 50 books on a shelf, each with a title and an author, newest first.' },
    { id: 'f3', text: 'One tap marks a book read, and one more marks it not read again.' }
  ];

  clearEmailError = effect(() => {
    this.email();
    this.emailError.set('');
    this.emailTaken.set(false);
    this.formError.set('');
  });

  clearPasswordError = effect(() => {
    this.password();
    this.passwordError.set('');
  });

  submit() {
    if (this.submitting() || this.created()) return;

    const address = this.email().trim();
    const secret = this.password();
    let invalid = false;

    if (!address) {
      this.emailError.set('Enter the email address you will sign in with.');
      invalid = true;
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(address)) {
      this.emailError.set('That is not a valid email address. Check the @ sign and the domain.');
      invalid = true;
    }

    if (!secret) {
      this.passwordError.set('Choose a password for this account.');
      invalid = true;
    } else if (secret.length < 10) {
      this.passwordError.set('Use at least 10 characters. Yours has ' + secret.length + '.');
      invalid = true;
    }

    if (invalid) return;

    this.formError.set('');
    this.submitting.set(true);

    setTimeout(() => {
      this.submitting.set(false);
      const taken = this.registered.indexOf(address.toLowerCase()) > -1;

      if (taken) {
        const tries = this.attempts() + 1;
        this.attempts.set(tries);
        this.emailTaken.set(true);
        this.emailError.set('That email is already in use.');
        if (tries >= 3) {
          this.formError.set('Three sign-up attempts in a row were refused, so this browser is paused for a minute. Your email and password are still in the fields.');
        }
        return;
      }

      this.attempts.set(0);
      this.createdEmail.set(address);
      this.created.set(true);
    }, 900);
  }

  startOver() {
    this.created.set(false);
    this.createdEmail.set('');
    this.email.set('');
    this.password.set('');
    this.showPassword.set(false);
    this.attempts.set(0);
    this.formError.set('');
  }
}
