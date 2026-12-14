import { TestBed } from "@angular/core/testing";
import { provideRouter } from "@angular/router";

import { api } from "@/api/client";

import Screen from "./shelf-detail.component";

const SELECTED_SHELF_KEY = "b2:selected-shelf";

function ok(data: unknown) {
  return { data, error: undefined, response: new Response(null, { status: 200 }) } as never;
}

function fail(status: number, code: string, message: string) {
  return {
    data: undefined,
    error: { code, message },
    response: new Response(null, { status }),
  } as never;
}

function select(id: string, name: string) {
  window.sessionStorage.setItem(SELECTED_SHELF_KEY, JSON.stringify({ id, name }));
}

async function setup() {
  TestBed.configureTestingModule({
    imports: [Screen],
    providers: [provideRouter([{ path: "shelves", component: class ShelvesStub {} }])],
  });
  const fixture = TestBed.createComponent(Screen);
  fixture.detectChanges();
  await (fixture.componentInstance as InstanceType<typeof Screen>).ready;
  fixture.detectChanges();
  await fixture.whenStable();
  return fixture;
}

describe("shelf screen", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    window.sessionStorage.clear();
  });

  it("[AC-011] loads only the books of the shelf that was opened", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );

    const fixture = await setup();

    expect(api.GET).toHaveBeenCalledWith("/api/shelves/{shelfId}/books", {
      params: { path: { shelfId: "shf_1" } },
    });
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Piranesi");
    expect(text).toContain("To Read");
  });

  it("[AC-012] a shelf reported not found shows a generic not-found state and no shelf content", async () => {
    select("shf_other", "Someone else's shelf");
    vi.spyOn(api, "GET").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));

    const fixture = await setup();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("This shelf could not be found");
    expect(text).toContain("It does not exist, or it is not yours to see.");
    expect(text).not.toContain("Someone else's shelf");
  });

  it("[AC-012] opening the screen with no shelf selected shows the same generic not-found state", async () => {
    const fixture = await setup();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("This shelf could not be found");
  });

  it("[AC-013] marking a book read that is reported not found removes it and shows a generic message", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "PATCH").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));
    await component.toggleRead(component.books()[0]);
    await fixture.whenStable();

    expect(component.books().length).toBe(0);
    expect(component.listError()).toBe(
      "Piranesi is no longer on this shelf, so it could not be updated.",
    );
  });

  it("[AC-013] deleting a book that is reported not found removes it and shows a generic message", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "DELETE").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));
    await component.confirmDelete(component.books()[0]);
    await fixture.whenStable();

    expect(component.books().length).toBe(0);
    expect(component.listError()).toContain("Piranesi was already deleted");
  });

  it("[AC-013] adding a book to a shelf that is reported not found shows the generic not-found state", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    component.title.set("New book");
    component.author.set("Some author");
    vi.spyOn(api, "POST").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));
    await component.addBook();
    await fixture.whenStable();

    expect(component.notFound()).toBe(true);
  });

  it("[AC-022] adding a book with a title and an author adds it to the shelf as not-read", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    component.title.set("Piranesi");
    component.author.set("Susanna Clarke");
    vi.spyOn(api, "POST").mockResolvedValue(
      ok({ id: "bk_9", title: "Piranesi", author: "Susanna Clarke", read: false }),
    );
    await component.addBook();
    await fixture.whenStable();

    expect(api.POST).toHaveBeenCalledWith("/api/shelves/{shelfId}/books", {
      params: { path: { shelfId: "shf_1" } },
      body: { title: "Piranesi", author: "Susanna Clarke" },
    });
    expect(component.books().length).toBe(1);
    expect(component.books()[0].title).toBe("Piranesi");
    expect(component.books()[0].read).toBe(false);
    expect(component.toast()).toContain("Piranesi is on To Read, marked not read.");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Piranesi is on To Read, marked not read.");
  });

  it("[AC-023] a missing title reports that title and author are required and does not add the book", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const postSpy = vi.spyOn(api, "POST");

    component.title.set("");
    component.author.set("Susanna Clarke");
    await component.addBook();
    await fixture.whenStable();

    expect(postSpy).not.toHaveBeenCalled();
    expect(component.books().length).toBe(0);
    expect(component.fieldErrors().title).toBe("Enter the book title.");
    expect(component.fieldErrors().author).toBe("");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Enter the book title.");
  });

  it("[AC-023] a missing author reports that title and author are required and does not add the book", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const postSpy = vi.spyOn(api, "POST");

    component.title.set("Piranesi");
    component.author.set("");
    await component.addBook();
    await fixture.whenStable();

    expect(postSpy).not.toHaveBeenCalled();
    expect(component.books().length).toBe(0);
    expect(component.fieldErrors().author).toBe("Enter the author.");
    expect(component.fieldErrors().title).toBe("");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Enter the author.");
  });

  it("[AC-024] a shelf already holding MAX_BOOKS_PER_SHELF books reports the shelf is full and does not add the book", async () => {
    select("shf_1", "To Read");
    const full = Array.from({ length: 50 }, (_, i) => ({
      id: "bk_" + i,
      title: "Book " + i,
      author: "Author " + i,
      read: false,
      createdAt: "2026-12-01T00:00:00",
    }));
    vi.spyOn(api, "GET").mockResolvedValue(ok(full));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const postSpy = vi.spyOn(api, "POST");

    component.title.set("One too many");
    component.author.set("Someone");
    await component.addBook();
    await fixture.whenStable();

    expect(postSpy).not.toHaveBeenCalled();
    expect(component.books().length).toBe(50);
    expect(component.formError()).toContain("To Read is full at 50 books.");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("To Read is full at 50 books.");
  });

  it("[AC-024] the backend reporting a full shelf (409) also reports the shelf is full and does not add the book", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    component.title.set("One too many");
    component.author.set("Someone");
    vi.spyOn(api, "POST").mockResolvedValue(fail(409, "SHELF_FULL", "Shelf is full"));
    await component.addBook();
    await fixture.whenStable();

    expect(component.books().length).toBe(0);
    expect(component.formError()).toContain("To Read is full at 50 books.");
  });

  it("[AC-025] lists the shelf's books newest-first, each with its title, author and read status", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_newest",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-10T00:00:00",
        },
        {
          id: "bk_middle",
          title: "Jonathan Strange & Mr Norrell",
          author: "Susanna Clarke",
          read: true,
          createdAt: "2026-12-05T00:00:00",
        },
        {
          id: "bk_oldest",
          title: "The Hobbit",
          author: "J.R.R. Tolkien",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    expect(component.books().map((b) => b.id)).toEqual(["bk_newest", "bk_middle", "bk_oldest"]);
    expect(component.books()[1].read).toBe(true);
    expect(component.books()[0].read).toBe(false);

    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Piranesi");
    expect(text).toContain("Susanna Clarke");
    expect(text).toContain("Jonathan Strange & Mr Norrell");
    expect(text).toContain("The Hobbit");
    expect(text).toContain("J.R.R. Tolkien");
    expect(text).toContain("Read");
    expect(text).toContain("Not read");

    const firstTitleIndex = text.indexOf("Piranesi");
    const secondTitleIndex = text.indexOf("Jonathan Strange & Mr Norrell");
    const thirdTitleIndex = text.indexOf("The Hobbit");
    expect(firstTitleIndex).toBeLessThan(secondTitleIndex);
    expect(secondTitleIndex).toBeLessThan(thirdTitleIndex);
  });

  it("[AC-027] toggling a not-read book marks it read", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "PATCH").mockResolvedValue(ok({ id: "bk_1", read: true }));
    await component.toggleRead(component.books()[0]);
    await fixture.whenStable();

    expect(api.PATCH).toHaveBeenCalledWith("/api/books/{bookId}/read", {
      params: { path: { bookId: "bk_1" } },
      body: { read: true },
    });
    expect(component.books()[0].read).toBe(true);
    expect(component.toast()).toBe("Piranesi is marked read.");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Mark not read");
  });

  it("[AC-028] toggling a read book marks it not-read", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: true,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "PATCH").mockResolvedValue(ok({ id: "bk_1", read: false }));
    await component.toggleRead(component.books()[0]);
    await fixture.whenStable();

    expect(api.PATCH).toHaveBeenCalledWith("/api/books/{bookId}/read", {
      params: { path: { bookId: "bk_1" } },
      body: { read: false },
    });
    expect(component.books()[0].read).toBe(false);
    expect(component.toast()).toBe("Piranesi is back to not read.");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Mark as read");
  });

  it("[AC-029] deleting a book removes it from the shelf and it no longer appears", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        {
          id: "bk_1",
          title: "Piranesi",
          author: "Susanna Clarke",
          read: false,
          createdAt: "2026-12-01T00:00:00",
        },
      ]),
    );
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "DELETE").mockResolvedValue(ok({ id: "bk_1" }));
    await component.confirmDelete(component.books()[0]);
    await fixture.whenStable();

    expect(api.DELETE).toHaveBeenCalledWith("/api/books/{bookId}", {
      params: { path: { bookId: "bk_1" } },
    });
    expect(component.books().length).toBe(0);
    expect(component.toast()).toBe("Piranesi is off To Read.");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Nothing on this shelf yet");
  });

  it("[AC-030] after deleting a book from a full shelf, a new book can be added", async () => {
    select("shf_1", "To Read");
    const full = Array.from({ length: 50 }, (_, i) => ({
      id: "bk_" + i,
      title: "Book " + i,
      author: "Author " + i,
      read: false,
      createdAt: "2026-12-01T00:00:00",
    }));
    vi.spyOn(api, "GET").mockResolvedValue(ok(full));
    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    vi.spyOn(api, "DELETE").mockResolvedValue(ok({ id: "bk_0" }));
    await component.confirmDelete(component.books()[0]);
    await fixture.whenStable();
    expect(component.books().length).toBe(49);

    component.title.set("New book");
    component.author.set("New author");
    vi.spyOn(api, "POST").mockResolvedValue(
      ok({ id: "bk_new", title: "New book", author: "New author", read: false }),
    );
    await component.addBook();
    await fixture.whenStable();

    expect(api.POST).toHaveBeenCalledWith("/api/shelves/{shelfId}/books", {
      params: { path: { shelfId: "shf_1" } },
      body: { title: "New book", author: "New author" },
    });
    expect(component.books().length).toBe(50);
    expect(component.formError()).toBe("");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("New book");
  });

  it("[AC-026] an empty shelf shows an empty list with no error", async () => {
    select("shf_1", "To Read");
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;

    expect(component.books().length).toBe(0);
    expect(component.listError()).toBe("");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("Nothing on this shelf yet");
    expect(text).not.toContain("did not come back from the server");
  });
});
