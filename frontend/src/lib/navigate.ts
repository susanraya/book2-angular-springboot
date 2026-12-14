import { inject } from "@angular/core";
import { Router, type CanActivateFn } from "@angular/router";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken } from "@/lib/api";

/**
 * `navigate(route)` in the preview moved between screens by their route slug. Here it is
 * real routing, so the slug the screen was written against becomes the path the router
 * mounted it at. This mirrors `route_to_url_path` on the Python side; the two must agree
 * or a link goes nowhere.
 */
export function toPath(route: string): string {
  const trimmed = route.trim().replace(/^\/+|\/+$/g, "");
  if (!trimmed) return "/";
  return (
    "/" +
    trimmed
      .split("/")
      .map((segment) =>
        segment.startsWith(":")
          ? segment
          : segment
              .toLowerCase()
              .replace(/[^a-z0-9]+/g, "-")
              .replace(/^-|-$/g, ""),
      )
      .join("/")
  );
}

/**
 * Guards every screen that only a signed-in user may open (AC-007, AC-008): a shelf or
 * book page opened without a valid session sends the visitor to the sign-in page instead
 * of showing it, and shelf or book data is never rendered along the way. There is no
 * session token until a sign-in succeeds, and sign-out removes it again, but a stored
 * token can still have gone stale (expired or revoked server-side), so every entry to a
 * guarded view confirms it against GET /api/me before anything behind the guard renders.
 */
export const requireSessionGuard: CanActivateFn = async () => {
  const router = inject(Router);
  if (!getSessionToken()) return router.parseUrl(toPath("sign-in"));

  const { error } = await api.GET("/api/me");
  if (error) {
    clearSessionToken();
    return router.parseUrl(toPath("sign-in"));
  }
  return true;
};
