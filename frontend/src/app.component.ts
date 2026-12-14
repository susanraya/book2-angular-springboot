import { Component } from "@angular/core";
import { RouterLink, RouterLinkActive, RouterOutlet, type Routes } from "@angular/router";

import { requireSessionGuard } from "@/lib/navigate";
import SignInScreen from "@/screens/sign-in.component";
import SignUpScreen from "@/screens/sign-up.component";
import ShelvesScreen from "@/screens/shelves.component";
import ShelfDetailScreen from "@/screens/shelf-detail.component";

/** The app's menu, drawn around every screen except the ones routed outside it. */
@Component({
  selector: "app-shell",
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div class="flex min-h-screen">
      <aside
        class="w-56 shrink-0 border-r p-4"
        style="background-color: var(--brand-surface); border-color: var(--brand-border)"
      >
        <p class="mb-4 px-3 text-sm font-semibold" style="font-family: var(--brand-font-heading)">
          book2 angular springboot
        </p>
        <nav aria-label="App menu" class="flex flex-col gap-1">
          <a
            routerLink="/shelves"
            routerLinkActive
            #link0="routerLinkActive"
            [class]="linkClass(link0.isActive)"
          >
            My shelves
          </a>
          <a
            routerLink="/shelf-detail"
            routerLinkActive
            #link1="routerLinkActive"
            [class]="linkClass(link1.isActive)"
          >
            Shelf
          </a>
        </nav>
      </aside>
      <main class="flex-1 overflow-auto">
        <router-outlet />
      </main>
    </div>
  `,
})
export class AppShellComponent {
  protected linkClass(active: boolean): string {
    return [
      "flex items-center gap-2 rounded-[var(--brand-radius)] px-3 py-2 text-sm font-medium transition-colors",
      active ? "bg-[var(--brand-hover)] text-[var(--brand-fg)]" : "text-[var(--brand-fg-muted)]",
    ].join(" ");
  }
}

// Screens shown before sign-in, or hidden from the menu, are routed outside it.
export const routes: Routes = [
  { path: "sign-in", component: SignInScreen },
  { path: "sign-up", component: SignUpScreen },
  {
    path: "",
    component: AppShellComponent,
    canActivate: [requireSessionGuard],
    canActivateChild: [requireSessionGuard],
    children: [
      { path: "shelves", component: ShelvesScreen },
      { path: "shelf-detail", component: ShelfDetailScreen },
    ],
  },
  { path: "**", redirectTo: "/sign-in" },
];

@Component({
  selector: "app-root",
  imports: [RouterOutlet],
  template: `<router-outlet />`,
})
export class AppComponent {}
