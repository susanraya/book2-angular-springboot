// @ts-nocheck -- generated from the approved design under its plain-JavaScript contract; not hand-written TypeScript.
import { Component, signal, computed } from "@angular/core";
import { FormsModule } from "@angular/forms";

import { api } from "@/api/client";
import { clearSessionToken } from "@/lib/api";
import { ScreenBase } from "@/lib/screen-base";
import { UI_KIT } from "@/lib/ui";

// The key shelves.component.ts writes the chosen shelf's id (and name, for the header
// while its books load) under, so the Shelf screen knows which shelf to open. A shelf
// this user does not own never appears here in the first place: GET /api/shelves only
// ever returns the signed-in user's own shelves.
export const SELECTED_SHELF_KEY = "b2:selected-shelf";

const template = `
<div class="b2-wrap min-h-screen w-full"
     [style.background-color]="brand.backgroundColor"
     [style.color]="brand.primaryColor"
     [style.font-family]="brand.fontBody"
     [style.--b2-fg]="brand.primaryColor">

  <style>
    .b2-wrap :focus-visible { outline: 2px solid var(--b2-fg); outline-offset: 2px; border-radius: 99px; }
    .b2-row { animation: b2-in 360ms cubic-bezier(0.2,0.75,0.2,1) both; }
    .b2-new > div:first-child { animation: b2-flash 360ms cubic-bezier(0.2,0.75,0.2,1) 2 alternate; }
    .b2-skel { animation: b2-pulse 1200ms cubic-bezier(0.2,0.75,0.2,1) infinite alternate; }
    .b2-link { transition: opacity 200ms cubic-bezier(0.2,0.75,0.2,1); }
    .b2-link:hover { opacity: 0.62; text-decoration: underline; text-underline-offset: 4px; }
    @keyframes b2-in { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: none; } }
    @keyframes b2-flash { from { transform: none; } to { transform: translateX(4px); } }
    @keyframes b2-pulse { from { opacity: 1; } to { opacity: 0.45; } }
    @media (prefers-reduced-motion: reduce) {
      .b2-wrap *, .b2-row, .b2-new > div:first-child, .b2-skel {
        animation-duration: 1ms !important; animation-iteration-count: 1 !important; transition-duration: 1ms !important;
      }
    }
  </style>

  <div class="mx-auto w-full max-w-[880px] px-[16px] pb-[36px] pt-[35px]">

    <header class="flex flex-wrap items-start justify-between gap-[16px]">
      <div>
        <h1 class="text-[28px] font-semibold leading-[1.2] tracking-tight">My shelves</h1>
        <p class="mt-[7px] text-[15px] leading-[1.5]" [style.color]="brand.neutralColor">
          Signed in as susan.raya&#64;quorq.ai. {{ shelves().length }} shelves, {{ totalBooks() }} books, all yours alone.
        </p>
      </div>
      <button uiButton variant="secondary" size="sm" class="min-h-[44px]" (click)="signOut()">
        <ui-icon name="ArrowLeft" class="h-4 w-4" aria-hidden="true"></ui-icon>
        Sign out
      </button>
    </header>

    <section class="mt-[21px] p-[21px]"
             [style.border-radius.px]="50"
             [style.background]="surface()"
             [style.border]="'1px solid ' + tint(14)"
             [style.box-shadow]="shadow">
      <h2 class="text-[16px] font-semibold">Create a shelf</h2>
      <p class="mt-[7px] text-[15px] leading-[1.5]" [style.color]="brand.neutralColor">
        Give it a name up to 100 characters. Each name can only be used once in your library.
      </p>

      <div class="mt-[16px] flex flex-wrap items-end gap-[12px]">
        <div class="min-w-[240px] flex-1">
          <label uiLabel for="shelf-name" class="block text-[13px] font-medium">Shelf name</label>
          <input uiInput id="shelf-name" class="mt-[7px] w-full min-h-[44px] text-[16px]"
                 [(ngModel)]="newName"
                 (keydown.enter)="createShelf()"
                 [attr.aria-invalid]="createError() ? 'true' : null"
                 aria-describedby="shelf-name-help" />
        </div>
        <button uiButton class="min-h-[44px] px-[21px] text-[15px]" (click)="createShelf()">
          <ui-icon name="Plus" class="h-4 w-4" aria-hidden="true"></ui-icon>
          Create shelf
        </button>
      </div>

      <p id="shelf-name-help" class="mt-[7px] text-[13px] leading-[1.5]"
         [style.color]="createError() ? brand.primaryColor : brand.neutralColor">
        @if (createError()) {
          <span class="inline-flex items-center gap-[7px] font-medium">
            <ui-icon name="AlertCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>{{ createError() }}
          </span>
        } @else {
          {{ newName().length }}/100 characters used.
        }
      </p>
    </section>

    <div class="mt-[12px] min-h-[24px]" aria-live="polite">
      @if (notice()) {
        <span class="b2-row inline-flex items-center gap-[7px] rounded-[99px] px-[16px] py-[7px] text-[15px]"
              [style.background]="tint(8)" [style.border]="'1px solid ' + tint(14)">
          <ui-icon name="CheckCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>{{ notice() }}
        </span>
      }
    </div>

    <hr uiSeparator class="my-[21px]" [style.border-color]="tint(12)" />

    <div class="flex flex-wrap items-end justify-between gap-[16px]">
      <div class="min-w-[220px] flex-1 max-w-[340px]">
        <label uiLabel for="shelf-search" class="block text-[13px] font-medium">Find a shelf</label>
        <input uiInput id="shelf-search" type="search" class="mt-[7px] w-full min-h-[44px] text-[16px]"
               [(ngModel)]="query" />
      </div>
      <div class="flex items-center gap-[12px] text-[15px]" [style.color]="brand.neutralColor">
        <span [style.font-variant-numeric]="'tabular-nums'">{{ syncLabel() }}</span>
        <button uiButton variant="ghost" size="sm" class="min-h-[44px]" (click)="refresh()" [disabled]="loading()">
          <ui-icon name="Download" class="h-4 w-4" aria-hidden="true"></ui-icon>
          {{ loading() ? 'Refreshing' : 'Refresh' }}
        </button>
      </div>
    </div>

    @if (loadError()) {
      <div class="b2-row mt-[16px] flex flex-wrap items-center justify-between gap-[12px] rounded-[50px] px-[21px] py-[16px]"
           role="status"
           [style.background]="tint(8)" [style.border]="'1px solid ' + tint(22)">
        <p class="text-[15px] leading-[1.5]">
          <ui-icon name="AlertCircle" class="mr-[7px] inline h-4 w-4 align-[-3px]" aria-hidden="true"></ui-icon>
          The shelf list did not come back from the server. The shelves below are the ones already loaded.
        </p>
        <button uiButton variant="secondary" size="sm" class="min-h-[44px]" (click)="refresh()">Try again</button>
      </div>
    }

    <h2 class="sr-only">Your shelves</h2>

    @if (loading()) {
      <ul class="mt-[16px] space-y-[12px]" role="list" aria-label="Loading your shelves">
        @for (row of skeleton; track row) {
          <li class="b2-skel h-[78px] rounded-[99px]"
              [style.background]="tint(7)" [style.border]="'1px solid ' + tint(10)"></li>
        }
      </ul>
      <p class="mt-[12px] text-[15px]" [style.color]="brand.neutralColor">Reading your shelves from the library.</p>
    } @else if (shelves().length === 0) {
      <div class="mt-[16px] rounded-[50px] px-[21px] py-[35px]"
           [style.background]="surface()" [style.border]="'1px solid ' + tint(14)" [style.box-shadow]="shadow">
        <ui-empty title="Your library has no shelves yet"
                  description="A shelf is just a name, like To Read or Finished 2026. Books go on it afterwards.">
          <button uiButton class="min-h-[44px]" (click)="suggestName()">Start with a To Read shelf</button>
        </ui-empty>
      </div>
    } @else if (rows().length === 0) {
      <div class="mt-[16px] rounded-[50px] px-[21px] py-[35px]"
           [style.background]="surface()" [style.border]="'1px solid ' + tint(14)" [style.box-shadow]="shadow">
        <ui-empty title="No shelf matches that search"
                  [description]="'Nothing in your ' + shelves().length + ' shelves is named like &quot;' + query() + '&quot;.'">
          <button uiButton variant="secondary" class="min-h-[44px]" (click)="clearSearch()">Clear the search</button>
        </ui-empty>
      </div>
    } @else {
      <ul class="mt-[16px] space-y-[12px]" role="list">
        @for (s of rows(); track s.id) {
          <li class="b2-row" [class.b2-new]="highlightId() === s.id">
            <div class="flex flex-wrap items-center gap-[16px] rounded-[99px] px-[21px] py-[16px]"
                 [style.background]="surface()"
                 [style.border]="'1px solid ' + tint(14)"
                 [style.box-shadow]="shadow">

              <span class="hidden items-end gap-[4px] sm:flex" aria-hidden="true">
                @for (bar of s.spines; track $index) {
                  <span class="w-[4px] rounded-[4px]"
                        [style.height.px]="bar.h"
                        [style.background]="tint(60)"
                        [style.border]="'1px solid ' + tint(30)"></span>
                }
                @if (s.books === 0) {
                  <span class="block h-[2px] w-[28px] rounded-[4px]" [style.background]="tint(20)"></span>
                }
              </span>

              <div class="min-w-[180px] flex-1">
                @if (renamingId() === s.id) {
                  <label uiLabel [for]="'rename-' + s.id" class="block text-[13px] font-medium">New name for {{ s.name }}</label>
                  <div class="mt-[7px] flex flex-wrap items-center gap-[7px]">
                    <input uiInput [id]="'rename-' + s.id" class="min-h-[44px] w-full max-w-[280px] text-[16px]"
                           [(ngModel)]="renameName"
                           (keydown.enter)="saveRename(s)"
                           (keydown.escape)="cancelRename()"
                           [attr.aria-invalid]="renameError() ? 'true' : null" />
                    <button uiButton size="sm" class="min-h-[44px]" (click)="saveRename(s)">Save name</button>
                    <button uiButton variant="ghost" size="sm" class="min-h-[44px]" (click)="cancelRename()">Cancel</button>
                  </div>
                  @if (renameError()) {
                    <p class="mt-[7px] text-[13px] font-medium leading-[1.5]">
                      <ui-icon name="AlertCircle" class="mr-[7px] inline h-4 w-4 align-[-3px]" aria-hidden="true"></ui-icon>{{ renameError() }}
                    </p>
                  }
                } @else {
                  <button class="b2-link text-left text-[16px] font-semibold" (click)="openShelf(s)">{{ s.name }}</button>
                  <p class="mt-[7px] text-[15px] leading-[1.5]" [style.color]="brand.neutralColor"
                     [style.font-variant-numeric]="'tabular-nums'">
                    @if (s.books === 0) {
                      No books yet.
                    } @else {
                      {{ s.books }} books on this shelf.
                    }
                  </p>
                }
              </div>

              <span class="inline-flex items-center gap-[7px] rounded-[99px] px-[12px] py-[7px] text-[13px] font-medium"
                    [style.font-variant-numeric]="'tabular-nums'"
                    [style.background]="s.full ? tint(92) : tint(7)"
                    [style.color]="s.full ? brand.backgroundColor : brand.primaryColor"
                    [style.border]="'1px solid ' + tint(s.full ? 92 : 14)">
                @if (s.full) {
                  <ui-icon name="AlertCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>Shelf full, 50 of 50
                } @else {
                  {{ s.books }} of 50 books
                }
              </span>

              <span class="flex items-center gap-[7px]">
                <button uiButton variant="secondary" size="sm" class="min-h-[44px]" (click)="openShelf(s)">
                  Open
                  <ui-icon name="ChevronRight" class="h-4 w-4" aria-hidden="true"></ui-icon>
                </button>
                <button uiButton variant="ghost" size="sm" class="min-h-[44px]" (click)="startRename(s)">
                  <ui-icon name="Edit" class="h-4 w-4" aria-hidden="true"></ui-icon>
                  Rename
                </button>
                <button uiButton variant="ghost" size="sm" class="min-h-[44px]" (click)="askDelete(s)">
                  <ui-icon name="Trash" class="h-4 w-4" aria-hidden="true"></ui-icon>
                  Delete
                </button>
              </span>
            </div>

            @if (confirmId() === s.id) {
              <div class="b2-row mt-[7px] flex flex-wrap items-center justify-between gap-[12px] rounded-[50px] px-[21px] py-[16px]"
                   [style.background]="tint(8)" [style.border]="'1px solid ' + tint(22)">
                <p class="text-[15px] leading-[1.5]">
                  Delete "{{ s.name }}"@if (s.books > 0) { and the {{ s.books }} books on it}? This cannot be undone.
                </p>
                <span class="flex items-center gap-[7px]">
                  <button uiButton size="sm" class="min-h-[44px]" (click)="deleteShelf(s)">Delete shelf</button>
                  <button uiButton variant="ghost" size="sm" class="min-h-[44px]" (click)="cancelDelete()">Keep shelf</button>
                </span>
              </div>
            }
          </li>
        }
      </ul>
    }

    <hr uiSeparator class="mt-[35px]" [style.border-color]="tint(12)" />
    <footer class="pt-[16px] text-[15px] leading-[1.5]" [style.color]="brand.neutralColor">
      <p>Every shelf holds up to 50 books. Only you can open these shelves, and a shelf you do not own is reported as not found.</p>
    </footer>
  </div>
</div>
`;

@Component({
  selector: "app-shelves-screen",
  imports: [...UI_KIT, FormsModule],
  template,
})
export default class Screen extends ScreenBase {
  maxBooks = 50;
  heights = [20, 26, 16, 22, 28, 18, 24, 14, 26, 20, 16, 22];
  skeleton = ["a", "b", "c"];
  shadow = "rgba(0, 0, 0, 0.05) 0px 1px 2px 0px, rgba(255, 255, 255, 0.35) 0px 1px 0px 0px inset";

  // The signed-in user's own shelves, and nothing else: GET /api/shelves never returns
  // another user's shelves (AC-011).
  shelves = signal([]);

  query = signal("");
  newName = signal("");
  renameName = signal("");
  createError = signal("");
  renameError = signal("");
  renamingId = signal(null);
  confirmId = signal(null);
  highlightId = signal(null);
  notice = signal("");
  loading = signal(true);
  loadError = signal(false);
  syncLabel = signal("Loading");

  totalBooks = computed(() => this.shelves().reduce((sum, s) => sum + s.books, 0));

  rows = computed(() => {
    const q = this.query().trim().toLowerCase();
    return this.shelves()
      .filter((s) => !q || s.name.toLowerCase().indexOf(q) > -1)
      .map((s) => ({
        id: s.id,
        name: s.name,
        books: s.books,
        full: s.books >= this.maxBooks,
        spines: this.spines(s),
      }));
  });

  // Exposed so tests can await the initial load the constructor kicks off, since it is
  // not triggered by a DOM event or a template effect that the zoneless scheduler
  // already tracks.
  ready;

  constructor() {
    super();
    this.ready = this.load();
  }

  spines(s) {
    const n = Math.min(s.books, 12);
    const out = [];
    for (let i = 0; i < n; i++) {
      out.push({ h: this.heights[i % 12] });
    }
    return out;
  }

  tint(pct) {
    return "color-mix(in srgb, " + this.brand.primaryColor + " " + pct + "%, transparent)";
  }

  surface() {
    return "color-mix(in srgb, white 70%, " + this.brand.backgroundColor + ")";
  }

  nameTaken(name, skipId) {
    const lower = name.toLowerCase();
    return this.shelves().some((s) => s.id !== skipId && s.name.toLowerCase() === lower);
  }

  async load() {
    this.loading.set(true);
    this.loadError.set(false);
    const { data, error } = await api.GET("/api/shelves");
    this.loading.set(false);
    if (error) {
      this.loadError.set(true);
      return;
    }
    const list = Array.isArray(data) ? data : [];
    this.shelves.set(list.map((s) => ({ id: s.id, name: s.name, books: s.bookCount ?? 0 })));
    this.syncLabel.set("Loaded just now");
  }

  async createShelf() {
    const name = this.newName().trim();
    if (!name) {
      this.createError.set("Type a name before creating the shelf.");
      return;
    }
    if (name.length > 100) {
      this.createError.set("That name is " + name.length + " characters. Shelf names stop at 100.");
      return;
    }
    if (this.nameTaken(name, null)) {
      this.createError.set('You already have a shelf called "' + name + '". Pick another name.');
      return;
    }
    const { data, error, response } = await api.POST("/api/shelves", { body: { name } });
    if (error) {
      if (response && response.status === 409) {
        this.createError.set('You already have a shelf called "' + name + '". Pick another name.');
      } else {
        this.createError.set(
          (error && error.message) || "That name is not allowed. Try a different one.",
        );
      }
      return;
    }
    const id = (data && data.id) || "shf_" + Date.now();
    this.shelves.update((list) => [
      { id: id, name: (data && data.name) || name, books: 0 },
      ...list,
    ]);
    this.createError.set("");
    this.newName.set("");
    this.query.set("");
    this.highlightId.set(id);
    this.notice.set('Shelf "' + name + '" created. It holds no books yet.');
  }

  suggestName() {
    this.newName.set("To Read");
    this.createError.set("");
    this.notice.set("Name filled in. Press Create shelf when you are ready.");
  }

  clearSearch() {
    this.query.set("");
  }

  startRename(s) {
    this.confirmId.set(null);
    this.renameError.set("");
    this.renamingId.set(s.id);
    this.renameName.set(s.name);
  }

  cancelRename() {
    this.renamingId.set(null);
    this.renameError.set("");
  }

  async saveRename(s) {
    const name = this.renameName().trim();
    if (!name) {
      this.renameError.set("A shelf needs a name. Type one or cancel.");
      return;
    }
    if (name.length > 100) {
      this.renameError.set("That name is " + name.length + " characters. Shelf names stop at 100.");
      return;
    }
    if (this.nameTaken(name, s.id)) {
      this.renameError.set('"' + name + '" is taken by another of your shelves.');
      return;
    }
    const { error, response } = await api.PATCH("/api/shelves/{shelfId}", {
      params: { path: { shelfId: s.id } },
      body: { name },
    });
    if (error) {
      if (response && response.status === 404) {
        // Not found covers both "already deleted" and "not actually yours": either way,
        // nothing about the shelf is revealed (AC-012, AC-013).
        this.renamingId.set(null);
        this.renameError.set("");
        this.shelves.update((list) => list.filter((item) => item.id !== s.id));
        this.notice.set("That shelf could not be found. It may already be gone.");
        return;
      }
      if (response && response.status === 409) {
        this.renameError.set('"' + name + '" is taken by another of your shelves.');
      } else {
        this.renameError.set(
          (error && error.message) || "That name is not allowed. Try a different one.",
        );
      }
      return;
    }
    const old = s.name;
    this.shelves.update((list) =>
      list.map((item) => (item.id === s.id ? Object.assign({}, item, { name: name }) : item)),
    );
    this.renamingId.set(null);
    this.renameError.set("");
    this.highlightId.set(s.id);
    this.notice.set('"' + old + '" is now called "' + name + '".');
  }

  askDelete(s) {
    this.renamingId.set(null);
    this.confirmId.set(s.id);
  }

  cancelDelete() {
    this.confirmId.set(null);
  }

  async deleteShelf(s) {
    const { error, response } = await api.DELETE("/api/shelves/{shelfId}", {
      params: { path: { shelfId: s.id } },
    });
    this.confirmId.set(null);
    if (error && !(response && response.status === 404)) {
      this.notice.set('"' + s.name + '" could not be deleted. Try again.');
      return;
    }
    this.shelves.update((list) => list.filter((item) => item.id !== s.id));
    if (error && response && response.status === 404) {
      // Not found covers both "already deleted" and "not actually yours": either way,
      // nothing about the shelf is revealed (AC-012, AC-013).
      this.notice.set("That shelf could not be found. It may already be gone.");
      return;
    }
    this.notice.set(
      s.books > 0
        ? 'Shelf "' + s.name + '" and its ' + s.books + " books are deleted."
        : 'Shelf "' + s.name + '" is deleted.',
    );
  }

  openShelf(s) {
    try {
      window.sessionStorage.setItem(SELECTED_SHELF_KEY, JSON.stringify({ id: s.id, name: s.name }));
    } catch {
      // Storage unavailable: the Shelf screen falls back to its own not-found state.
    }
    this.navigate("shelf-detail");
  }

  async signOut() {
    await api.POST("/api/auth/sign-out");
    clearSessionToken();
    this.navigate("sign-in");
  }

  async refresh() {
    if (this.loading()) return;
    await this.load();
    if (!this.loadError()) {
      this.notice.set("Shelf list is up to date.");
    }
  }
}
