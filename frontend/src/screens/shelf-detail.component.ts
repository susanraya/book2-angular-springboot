// @ts-nocheck -- generated from the approved design under its plain-JavaScript contract; not hand-written TypeScript.

import { Component, signal, computed } from "@angular/core";
import { FormsModule } from "@angular/forms";

import { api } from "@/api/client";
import { ScreenBase } from "@/lib/screen-base";
import { UI_KIT } from "@/lib/ui";

// Matches the key shelves.component.ts writes when a shelf is opened: the id of the
// shelf to show, and its name so the header has something to show while its books load.
const SELECTED_SHELF_KEY = "b2:selected-shelf";

const template = `
<style>
  .b2 :focus-visible { outline: 2px solid currentColor; outline-offset: 2px; }
  .b2-in { animation: b2-in 360ms cubic-bezier(0.2, 0.75, 0.2, 1) both; }
  @keyframes b2-in { from { opacity: 0; transform: translateY(-8px); } to { opacity: 1; transform: none; } }
  .b2-pulse { animation: b2-pulse 1400ms cubic-bezier(0.2, 0.75, 0.2, 1) infinite; }
  @keyframes b2-pulse { 0%, 100% { opacity: .5 } 50% { opacity: .18 } }
  .b2-row { transition: background-color 200ms cubic-bezier(0.2, 0.75, 0.2, 1); }
  @media (prefers-reduced-motion: reduce) {
    .b2-in, .b2-pulse { animation: none !important; }
    .b2 * { transition-duration: 1ms !important; }
  }
</style>

<div class="b2 min-h-full w-full"
     [style.background-color]="brand.backgroundColor"
     [style.color]="brand.primaryColor"
     [style.font-family]="brand.fontBody">
  <div class="mx-auto w-full max-w-[880px] px-[21px] pb-[36px] pt-[35px]">

    <button type="button" (click)="navigate('shelves')"
            class="inline-flex h-[44px] items-center gap-[7px] rounded-[99px] px-[12px] text-[15px] font-medium b2-row hover:bg-black/[0.04]"
            [style.color]="brand.neutralColor">
      <ui-icon name="ArrowLeft" class="h-4 w-4" aria-hidden="true"></ui-icon>
      All shelves
    </button>

    @if (notFound()) {
      <section class="mt-[21px] rounded-[50px] border px-[35px] py-[35px]"
               [style.background-color]="'rgba(255,255,255,0.78)'"
               [style.border-color]="tint(12)"
               [style.box-shadow]="glass">
        <ui-empty title="This shelf could not be found"
                  description="It does not exist, or it is not yours to see.">
          <button type="button" uiButton (click)="navigate('shelves')"
                  class="inline-flex h-[44px] items-center gap-[7px] rounded-[99px] px-[21px] text-[15px] font-semibold"
                  [style.background-color]="brand.primaryColor"
                  [style.color]="'rgba(255,255,255,0.96)'">
            Back to my shelves
          </button>
        </ui-empty>
      </section>
    } @else {

    <header class="mt-[12px] flex flex-wrap items-end justify-between gap-[12px]">
      <div>
        <h1 class="text-[32px] font-semibold leading-tight tracking-tight">{{ shelf().name }}</h1>
        <p class="mt-[7px] text-[15px]" [style.color]="brand.neutralColor">
          {{ synced() }}.
        </p>
      </div>
      <button type="button" uiButton variant="secondary" (click)="refresh()" [disabled]="loading()"
              class="h-[44px] rounded-[99px] border px-[21px] text-[15px] font-medium disabled:opacity-60"
              [style.background-color]="'rgba(255,255,255,0.72)'"
              [style.border-color]="tint(14)"
              [style.color]="brand.primaryColor">
        {{ loading() ? 'Refreshing' : 'Refresh list' }}
      </button>
    </header>

    <!-- Signature: the 50-slot shelf strip -->
    <section class="mt-[21px] rounded-[50px] border px-[35px] py-[21px]"
             [style.background-color]="'rgba(255,255,255,0.62)'"
             [style.border-color]="tint(10)"
             [style.box-shadow]="glass">
      <h2 class="sr-only">Shelf capacity</h2>
      <div class="flex items-end gap-[4px]" aria-hidden="true">
        @for (slot of slots(); track $index) {
          <span class="w-[4px] rounded-[4px]"
                [style.height]="slot === 'free' ? '10px' : '22px'"
                [style.background-color]="slot === 'read' ? brand.primaryColor : (slot === 'unread' ? tint(32) : tint(9))"></span>
        }
      </div>
      <p class="mt-[12px] text-[15px]" [style.color]="brand.neutralColor">
        <span class="font-semibold" [style.color]="brand.primaryColor" style="font-variant-numeric: tabular-nums;">{{ books().length }} of {{ MAX }}</span>
        slots used. {{ readCount() }} read, {{ books().length - readCount() }} not read.
        {{ remaining() }} free.
      </p>
    </section>

    <!-- Focal point: add a book -->
    <section class="mt-[21px] rounded-[50px] border px-[35px] py-[35px]"
             [style.background-color]="'rgba(255,255,255,0.78)'"
             [style.border-color]="tint(12)"
             [style.box-shadow]="glass">
      <h2 class="text-[16px] font-semibold">Add a book</h2>
      <p class="mt-[7px] text-[15px]" [style.color]="brand.neutralColor">
        Title and author are both required. New books land at the top of the shelf, marked not read.
      </p>

      <form class="mt-[21px]" (ngSubmit)="addBook()" novalidate>
        <div class="flex flex-col gap-[16px] sm:flex-row">
          <div class="flex-1">
            <label uiLabel for="book-title" class="text-[15px] font-medium">Title</label>
            <input uiInput id="book-title" name="title" [(ngModel)]="title"
                   [attr.aria-invalid]="fieldErrors().title ? 'true' : null"
                   [attr.aria-describedby]="fieldErrors().title ? 'title-error' : null"
                   class="mt-[7px] h-[44px] w-full rounded-[99px] border px-[21px] text-[16px]"
                   [style.background-color]="'rgba(255,255,255,0.9)'"
                   [style.border-color]="fieldErrors().title ? brand.primaryColor : tint(16)" />
            @if (fieldErrors().title) {
              <p id="title-error" class="mt-[7px] flex items-center gap-[7px] px-[12px] text-[15px] font-medium">
                <ui-icon name="AlertCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>
                {{ fieldErrors().title }}
              </p>
            }
          </div>
          <div class="flex-1">
            <label uiLabel for="book-author" class="text-[15px] font-medium">Author</label>
            <input uiInput id="book-author" name="author" [(ngModel)]="author"
                   [attr.aria-invalid]="fieldErrors().author ? 'true' : null"
                   [attr.aria-describedby]="fieldErrors().author ? 'author-error' : null"
                   class="mt-[7px] h-[44px] w-full rounded-[99px] border px-[21px] text-[16px]"
                   [style.background-color]="'rgba(255,255,255,0.9)'"
                   [style.border-color]="fieldErrors().author ? brand.primaryColor : tint(16)" />
            @if (fieldErrors().author) {
              <p id="author-error" class="mt-[7px] flex items-center gap-[7px] px-[12px] text-[15px] font-medium">
                <ui-icon name="AlertCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>
                {{ fieldErrors().author }}
              </p>
            }
          </div>
        </div>

        <div class="mt-[21px] flex flex-wrap items-center gap-[12px]">
          <button type="submit" uiButton
                  class="inline-flex h-[44px] items-center gap-[7px] rounded-[99px] px-[21px] text-[15px] font-semibold b2-row"
                  [style.background-color]="brand.primaryColor"
                  [style.color]="'rgba(255,255,255,0.96)'">
            <ui-icon name="Plus" class="h-4 w-4" aria-hidden="true"></ui-icon>
            Add to shelf
          </button>
          <span class="text-[15px]" [style.color]="brand.neutralColor" style="font-variant-numeric: tabular-nums;">
            Room for {{ remaining() }} more books on this shelf.
          </span>
        </div>

        @if (formError()) {
          <p class="b2-in mt-[16px] flex items-start gap-[7px] rounded-[99px] border px-[21px] py-[12px] text-[15px] font-medium"
             [style.border-color]="tint(30)" [style.background-color]="tint(6)" role="alert">
            <ui-icon name="AlertCircle" class="mt-[2px] h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>
            {{ formError() }}
          </p>
        }
        @if (toast()) {
          <p class="b2-in mt-[16px] flex items-center justify-between gap-[12px] rounded-[99px] border px-[21px] py-[12px] text-[15px]"
             [style.border-color]="tint(16)" [style.background-color]="'rgba(255,255,255,0.9)'" role="status">
            <span class="flex items-center gap-[7px] font-medium">
              <ui-icon name="CheckCircle" class="h-4 w-4" aria-hidden="true"></ui-icon>
              {{ toast() }}
            </span>
            <button type="button" (click)="toast.set('')" aria-label="Dismiss this message"
                    class="flex h-[32px] w-[32px] items-center justify-center rounded-[99px] b2-row hover:bg-black/[0.06]">
              <ui-icon name="X" class="h-4 w-4" aria-hidden="true"></ui-icon>
            </button>
          </p>
        }
      </form>
    </section>

    <!-- List controls -->
    <div class="mt-[36px] flex flex-wrap items-end justify-between gap-[16px]">
      <div>
        <h2 class="text-[16px] font-semibold">On this shelf, newest first</h2>
        <p class="mt-[7px] text-[15px]" [style.color]="brand.neutralColor" style="font-variant-numeric: tabular-nums;">
          Showing {{ visible().length }} of {{ books().length }} books.
        </p>
      </div>
      <div class="w-full sm:w-[280px]">
        <label uiLabel for="shelf-search" class="text-[15px] font-medium">Search this shelf</label>
        <div class="relative mt-[7px]">
          <ui-icon name="Search" class="pointer-events-none absolute left-[16px] top-[14px] h-4 w-4" aria-hidden="true"></ui-icon>
          <input uiInput id="shelf-search" name="search" [(ngModel)]="query"
                 class="h-[44px] w-full rounded-[99px] border pl-[42px] pr-[16px] text-[16px]"
                 [style.background-color]="'rgba(255,255,255,0.78)'"
                 [style.border-color]="tint(14)" />
        </div>
      </div>
    </div>

    <div class="mt-[16px] inline-flex rounded-[99px] border p-[4px]" role="group" aria-label="Filter books by read status"
         [style.border-color]="tint(12)" [style.background-color]="'rgba(255,255,255,0.6)'">
      @for (f of filters; track f.value) {
        <button type="button" (click)="filter.set(f.value)" [attr.aria-pressed]="filter() === f.value"
                class="h-[36px] rounded-[99px] px-[16px] text-[15px] font-medium b2-row"
                [style.background-color]="filter() === f.value ? brand.primaryColor : 'transparent'"
                [style.color]="filter() === f.value ? 'rgba(255,255,255,0.96)' : brand.neutralColor"
                style="font-variant-numeric: tabular-nums;">
          {{ f.label }} ({{ count(f.value) }})
        </button>
      }
    </div>

    @if (listError()) {
      <p class="b2-in mt-[16px] flex items-start justify-between gap-[12px] rounded-[50px] border px-[21px] py-[16px] text-[15px]"
         [style.border-color]="tint(30)" [style.background-color]="tint(6)" role="alert">
        <span class="flex items-start gap-[7px]">
          <ui-icon name="AlertCircle" class="mt-[2px] h-4 w-4 shrink-0" aria-hidden="true"></ui-icon>
          {{ listError() }}
        </span>
        <button type="button" (click)="listError.set('')" aria-label="Dismiss this message"
                class="flex h-[32px] w-[32px] shrink-0 items-center justify-center rounded-[99px] b2-row hover:bg-black/[0.06]">
          <ui-icon name="X" class="h-4 w-4" aria-hidden="true"></ui-icon>
        </button>
      </p>
    }

    <!-- The list -->
    <section class="mt-[16px] rounded-[50px] border px-[35px] py-[12px]"
             [style.background-color]="'rgba(255,255,255,0.62)'"
             [style.border-color]="tint(10)"
             [style.box-shadow]="glass">
      @if (loading()) {
        <ul class="list-none">
          @for (s of [1, 2, 3, 4]; track s) {
            <li class="border-b py-[21px] last:border-b-0" [style.border-color]="tint(10)">
              <span class="b2-pulse block h-[16px] w-[55%] rounded-[99px]" [style.background-color]="tint(40)"></span>
              <span class="b2-pulse mt-[12px] block h-[12px] w-[32%] rounded-[99px]" [style.background-color]="tint(25)"></span>
            </li>
          }
        </ul>
        <p class="sr-only" role="status">Loading the books on this shelf.</p>
      } @else if (books().length === 0) {
        <div class="py-[35px]">
          <ui-empty title="Nothing on this shelf yet"
                    description="Add the first book with its title and author. It will show at the top, marked not read until you say otherwise.">
            <button type="button" uiButton (click)="focusTitle()"
                    class="inline-flex h-[44px] items-center gap-[7px] rounded-[99px] px-[21px] text-[15px] font-semibold"
                    [style.background-color]="brand.primaryColor"
                    [style.color]="'rgba(255,255,255,0.96)'">
              <ui-icon name="Plus" class="h-4 w-4" aria-hidden="true"></ui-icon>
              Add the first book
            </button>
          </ui-empty>
        </div>
      } @else if (visible().length === 0) {
        <div class="py-[35px]">
          <ui-empty title="No book matches that"
                    description="Nothing on this shelf fits the search and filter you have set. Try a shorter search, or look at all books.">
            <button type="button" uiButton variant="secondary" (click)="resetView()"
                    class="h-[44px] rounded-[99px] border px-[21px] text-[15px] font-medium"
                    [style.background-color]="'rgba(255,255,255,0.8)'"
                    [style.border-color]="tint(16)"
                    [style.color]="brand.primaryColor">
              Clear search and filter
            </button>
          </ui-empty>
        </div>
      } @else {
        <ul class="list-none">
          @for (b of visible(); track b.id) {
            <li class="border-b last:border-b-0" [style.border-color]="tint(10)"
                [class.b2-in]="b.isNew" (keydown.escape)="cancelDelete()">
              <div class="flex flex-wrap items-center justify-between gap-[12px] py-[21px]">
                <div class="min-w-[200px] flex-1">
                  <p class="text-[16px] font-semibold leading-snug">{{ b.title }}</p>
                  <p class="mt-[7px] text-[15px]" [style.color]="brand.neutralColor">by {{ b.author }}</p>
                  <p class="mt-[7px] text-[15px]" [style.color]="brand.neutralColor" style="font-variant-numeric: tabular-nums;">{{ b.added }}</p>
                </div>

                @if (confirmId() === b.id) {
                  <div class="flex flex-wrap items-center gap-[12px]">
                    <span class="text-[15px] font-medium">Delete {{ b.title }} from this shelf?</span>
                    <button type="button" uiButton (click)="confirmDelete(b)"
                            class="h-[44px] rounded-[99px] px-[21px] text-[15px] font-semibold"
                            [style.background-color]="brand.primaryColor"
                            [style.color]="'rgba(255,255,255,0.96)'">
                      Delete book
                    </button>
                    <button type="button" uiButton variant="secondary" (click)="cancelDelete()"
                            class="h-[44px] rounded-[99px] border px-[21px] text-[15px] font-medium"
                            [style.background-color]="'rgba(255,255,255,0.8)'"
                            [style.border-color]="tint(16)"
                            [style.color]="brand.primaryColor">
                      Keep it
                    </button>
                  </div>
                } @else {
                  <div class="flex items-center gap-[12px]">
                    <span class="inline-flex h-[32px] items-center gap-[7px] rounded-[99px] border px-[12px] text-[15px] font-medium"
                          [style.background-color]="b.read ? brand.primaryColor : 'transparent'"
                          [style.border-color]="b.read ? brand.primaryColor : tint(22)"
                          [style.color]="b.read ? 'rgba(255,255,255,0.96)' : brand.neutralColor">
                      @if (b.read) { <ui-icon name="Check" class="h-4 w-4" aria-hidden="true"></ui-icon> }
                      {{ b.read ? 'Read' : 'Not read' }}
                    </span>
                    <button type="button" (click)="toggleRead(b)" [attr.aria-pressed]="b.read"
                            class="h-[44px] rounded-[99px] border px-[16px] text-[15px] font-medium b2-row hover:bg-black/[0.04]"
                            [style.border-color]="tint(16)"
                            [style.background-color]="'rgba(255,255,255,0.7)'"
                            [style.color]="brand.primaryColor">
                      {{ b.read ? 'Mark not read' : 'Mark as read' }}
                    </button>
                    <button type="button" (click)="askDelete(b.id)"
                            [attr.aria-label]="'Delete ' + b.title"
                            class="flex h-[44px] w-[44px] items-center justify-center rounded-[99px] border b2-row hover:bg-black/[0.06]"
                            [style.border-color]="tint(16)"
                            [style.background-color]="'rgba(255,255,255,0.7)'">
                      <ui-icon name="Trash" class="h-4 w-4" aria-hidden="true"></ui-icon>
                    </button>
                  </div>
                }
              </div>
            </li>
          }
        </ul>
      }
    </section>

    <hr uiSeparator class="mt-[36px]" [style.border-color]="tint(10)" />
    <p class="mt-[16px] text-[15px]" [style.color]="brand.neutralColor">
      book2 angular springboot. Shelves and books are visible only to the account that owns them, so {{ userEmail }} sees this shelf and no one else does.
    </p>
    }
  </div>
</div>
`;

@Component({
  selector: "app-shelf-detail-screen",
  imports: [...UI_KIT, FormsModule],
  template,
})
export default class Screen extends ScreenBase {
  MAX = 50;
  glass = "rgba(0, 0, 0, 0.05) 0px 1px 2px 0px, rgba(255, 255, 255, 0.35) 0px 1px 0px 0px inset";
  userEmail = "susan.raya@quorq.ai";

  filters = [
    { value: "all", label: "All" },
    { value: "unread", label: "Not read" },
    { value: "read", label: "Read" },
  ];

  // The shelf this screen opens is the one shelves.component.ts stored just before
  // navigating here. No other shelf id ever reaches this screen's requests, and a shelf
  // the signed-in user does not own is never shown: the server reports it not found
  // (AC-011, AC-012) and this screen then shows a generic not-found state that reveals
  // nothing of its contents or existence.
  notFound = signal(false);
  shelf = signal({ id: null, name: "" });
  synced = signal("Loading");
  loading = signal(true);

  books = signal([]);

  title = signal("");
  author = signal("");
  query = signal("");
  filter = signal("all");
  fieldErrors = signal({ title: "", author: "" });
  formError = signal("");
  listError = signal("");
  toast = signal("");
  confirmId = signal(null);

  readCount = computed(() => this.books().filter((b) => b.read).length);
  remaining = computed(() => this.MAX - this.books().length);

  visible = computed(() => {
    const q = this.query().trim().toLowerCase();
    const f = this.filter();
    return this.books().filter((b) => {
      const byStatus = f === "all" ? true : f === "read" ? b.read : !b.read;
      const byText = q === "" ? true : (b.title + " " + b.author).toLowerCase().indexOf(q) > -1;
      return byStatus && byText;
    });
  });

  slots = computed(() => {
    const list = this.books();
    const out = [];
    for (let i = 0; i < this.MAX; i++) {
      const b = list[list.length - 1 - i];
      out.push(b ? (b.read ? "read" : "unread") : "free");
    }
    return out;
  });

  // Exposed so tests can await the initial load the constructor kicks off, since it is
  // not triggered by a DOM event or a template effect that the zoneless scheduler
  // already tracks.
  ready = Promise.resolve();

  constructor() {
    super();
    const selected = this.readSelection();
    if (!selected || !selected.id) {
      this.notFound.set(true);
      this.loading.set(false);
      return;
    }
    this.shelf.set({ id: selected.id, name: selected.name || "" });
    this.ready = this.load();
  }

  readSelection() {
    try {
      const raw = window.sessionStorage.getItem(SELECTED_SHELF_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  formatDate(value) {
    if (!value) return "just now";
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "just now";
    return date.toLocaleDateString("en-US", { day: "numeric", month: "long" });
  }

  async load() {
    this.loading.set(true);
    const { data, error, response } = await api.GET("/api/shelves/{shelfId}/books", {
      params: { path: { shelfId: this.shelf().id } },
    });
    this.loading.set(false);
    if (error) {
      if (response && response.status === 404) {
        this.notFound.set(true);
      } else {
        this.listError.set(
          "The books on this shelf did not come back from the server. Try refresh list.",
        );
      }
      return;
    }
    this.notFound.set(false);
    const list = Array.isArray(data) ? data : [];
    this.books.set(
      list.map((b) => ({
        id: b.id,
        title: b.title,
        author: b.author,
        read: Boolean(b.read),
        added: "Added " + this.formatDate(b.createdAt),
      })),
    );
    this.synced.set("Updated just now");
  }

  tint(pct) {
    return "color-mix(in srgb, " + this.brand.primaryColor + " " + pct + "%, transparent)";
  }

  count(value) {
    if (value === "all") return this.books().length;
    if (value === "read") return this.readCount();
    return this.books().length - this.readCount();
  }

  focusTitle() {
    const el = document.getElementById("book-title");
    if (el) el.focus();
  }

  async addBook() {
    const t = this.title().trim();
    const a = this.author().trim();
    const errs = {
      title: t ? "" : "Enter the book title.",
      author: a ? "" : "Enter the author.",
    };
    this.fieldErrors.set(errs);
    if (errs.title || errs.author) {
      this.formError.set("");
      this.toast.set("");
      return;
    }
    if (this.books().length >= this.MAX) {
      this.formError.set(
        this.shelf().name +
          " is full at " +
          this.MAX +
          " books. Delete a book to free a slot, then add this one again.",
      );
      return;
    }
    const { data, error, response } = await api.POST("/api/shelves/{shelfId}/books", {
      params: { path: { shelfId: this.shelf().id } },
      body: { title: t, author: a },
    });
    if (error) {
      if (response && response.status === 404) {
        this.notFound.set(true);
        return;
      }
      if (response && response.status === 409) {
        this.formError.set(
          this.shelf().name +
            " is full at " +
            this.MAX +
            " books. Delete a book to free a slot, then add this one again.",
        );
      } else {
        this.formError.set(
          (error && error.message) || "Both the title and the author are required.",
        );
      }
      return;
    }
    this.formError.set("");
    this.books.update((list) => [
      {
        id: (data && data.id) || "bk_" + Date.now(),
        title: (data && data.title) || t,
        author: (data && data.author) || a,
        read: false,
        added: "Added just now",
        isNew: true,
      },
      ...list,
    ]);
    this.toast.set(t + " is on " + this.shelf().name + ", marked not read.");
    this.listError.set("");
    this.title.set("");
    this.author.set("");
    this.focusTitle();
  }

  async toggleRead(book) {
    const { error, response } = await api.PATCH("/api/books/{bookId}/read", {
      params: { path: { bookId: book.id } },
      body: { read: !book.read },
    });
    if (error) {
      if (response && response.status === 404) {
        // Not found: nothing more is revealed about why (AC-012, AC-013).
        this.books.update((list) => list.filter((b) => b.id !== book.id));
        this.listError.set(book.title + " is no longer on this shelf, so it could not be updated.");
        this.toast.set("");
        return;
      }
      this.listError.set(book.title + " could not be updated. Try again.");
      return;
    }
    this.books.update((list) =>
      list.map((b) => (b.id === book.id ? { ...b, read: !b.read, isNew: false } : b)),
    );
    this.toast.set(book.title + (book.read ? " is back to not read." : " is marked read."));
  }

  askDelete(id) {
    this.confirmId.set(id);
  }

  cancelDelete() {
    this.confirmId.set(null);
  }

  async confirmDelete(book) {
    const { error, response } = await api.DELETE("/api/books/{bookId}", {
      params: { path: { bookId: book.id } },
    });
    this.confirmId.set(null);
    if (error && !(response && response.status === 404)) {
      this.listError.set(book.title + " could not be deleted. Try again.");
      return;
    }
    this.books.update((list) => list.filter((b) => b.id !== book.id));
    if (error && response && response.status === 404) {
      // Not found covers both "already deleted" and "not actually yours": either way,
      // nothing about the book is revealed (AC-012, AC-013).
      this.listError.set(
        book.title +
          " was already deleted in another session, so there was nothing left to remove. The shelf above is up to date.",
      );
      this.toast.set("");
      return;
    }
    this.listError.set("");
    this.toast.set(book.title + " is off " + this.shelf().name + ".");
  }

  resetView() {
    this.query.set("");
    this.filter.set("all");
  }

  async refresh() {
    if (this.loading()) return;
    this.confirmId.set(null);
    await this.load();
  }
}
