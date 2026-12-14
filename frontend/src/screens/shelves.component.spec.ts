import { TestBed } from "@angular/core/testing";
import { Router, provideRouter } from "@angular/router";

import { api } from "@/api/client";
import { getSessionToken, setSessionToken } from "@/lib/api";

import Screen, { SELECTED_SHELF_KEY } from "./shelves.component";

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

async function setup() {
  TestBed.configureTestingModule({
    imports: [Screen],
    providers: [
      provideRouter([
        { path: "sign-in", component: class SignInStub {} },
        { path: "shelf-detail", component: class ShelfDetailStub {} },
      ]),
    ],
  });
  const fixture = TestBed.createComponent(Screen);
  fixture.detectChanges();
  await (fixture.componentInstance as InstanceType<typeof Screen>).ready;
  fixture.detectChanges();
  await fixture.whenStable();
  return fixture;
}

describe("my shelves screen", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    window.sessionStorage.clear();
    window.localStorage.clear();
  });

  it("[AC-011] loads and shows only the signed-in user's own shelves", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        { id: "shf_1", name: "To Read", bookCount: 2 },
        { id: "shf_2", name: "Finished", bookCount: 0 },
      ]),
    );

    const fixture = await setup();

    expect(api.GET).toHaveBeenCalledWith("/api/shelves");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain("To Read");
    expect(text).toContain("Finished");
    expect(text).toContain("2 shelves");
  });

  it("[AC-013] renaming a shelf that is reported not found removes it and shows a generic message", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    vi.spyOn(api, "PATCH").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    component.startRename(shelf);
    component.renameName.set("New name");
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(component.shelves().some((s: { id: string }) => s.id === "shf_1")).toBe(false);
    expect(component.notice()).toBe("That shelf could not be found. It may already be gone.");
  });

  it("[AC-013] deleting a shelf that is reported not found removes it and shows a generic message", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    vi.spyOn(api, "DELETE").mockResolvedValue(fail(404, "NOT_FOUND", "Not found"));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    await component.deleteShelf(shelf);
    await fixture.whenStable();

    expect(component.shelves().length).toBe(0);
    expect(component.notice()).toBe("That shelf could not be found. It may already be gone.");
  });

  it("[AC-011] opening a shelf stores its id so the Shelf screen can only load that one", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    component.openShelf(component.shelves()[0]);
    await fixture.whenStable();

    const stored = window.sessionStorage.getItem(SELECTED_SHELF_KEY);
    expect(stored && JSON.parse(stored)).toEqual({ id: "shf_1", name: "To Read" });
    expect(TestBed.inject(Router).url).toBe("/shelf-detail");
  });

  it("[AC-006] signs out, ends the session and returns to the sign-in page", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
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

  it("[AC-014] creates a shelf with a valid name and shows it in the list", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    vi.spyOn(api, "POST").mockResolvedValue(ok({ id: "shf_new", name: "To Read" }));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const input: HTMLInputElement = fixture.nativeElement.querySelector("#shelf-name");
    input.value = "To Read";
    input.dispatchEvent(new Event("input"));
    await fixture.whenStable();

    await component.createShelf();
    await fixture.whenStable();

    expect(api.POST).toHaveBeenCalledWith("/api/shelves", { body: { name: "To Read" } });
    expect(component.shelves().some((s: { name: string }) => s.name === "To Read")).toBe(true);
    expect(component.createError()).toBe("");
    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(text).toContain('Shelf "To Read" created. It holds no books yet.');
  });

  it("[AC-015] does not create a shelf whose name is already used and reports it is taken", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    const post = vi.spyOn(api, "POST");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    component.newName.set("To Read");
    await component.createShelf();
    await fixture.whenStable();

    expect(post).not.toHaveBeenCalled();
    expect(component.shelves().length).toBe(1);
    expect(component.createError()).toBe(
      'You already have a shelf called "To Read". Pick another name.',
    );
  });

  it("[AC-015] reports the name is taken when the server rejects it as a duplicate", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    vi.spyOn(api, "POST").mockResolvedValue(fail(409, "SHELF_NAME_TAKEN", "Name is taken"));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    component.newName.set("To Read");
    await component.createShelf();
    await fixture.whenStable();

    expect(component.shelves().length).toBe(0);
    expect(component.createError()).toBe(
      'You already have a shelf called "To Read". Pick another name.',
    );
  });

  it("[AC-016] does not create a shelf when the name is empty and reports it is invalid", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const post = vi.spyOn(api, "POST");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    component.newName.set("   ");
    await component.createShelf();
    await fixture.whenStable();

    expect(post).not.toHaveBeenCalled();
    expect(component.shelves().length).toBe(0);
    expect(component.createError()).toBe("Type a name before creating the shelf.");
  });

  it("[AC-016] does not create a shelf when the name is longer than 100 characters and reports it is invalid", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
    const post = vi.spyOn(api, "POST");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const tooLong = "a".repeat(101);
    component.newName.set(tooLong);
    await component.createShelf();
    await fixture.whenStable();

    expect(post).not.toHaveBeenCalled();
    expect(component.shelves().length).toBe(0);
    expect(component.createError()).toBe("That name is 101 characters. Shelf names stop at 100.");
  });

  it("[AC-017] renames a shelf to a unique, valid name and updates it", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        { id: "shf_1", name: "To Read", bookCount: 0 },
        { id: "shf_2", name: "Finished", bookCount: 0 },
      ]),
    );
    vi.spyOn(api, "PATCH").mockResolvedValue(ok({ id: "shf_1", name: "Favourites" }));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    component.startRename(shelf);
    component.renameName.set("Favourites");
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(api.PATCH).toHaveBeenCalledWith("/api/shelves/{shelfId}", {
      params: { path: { shelfId: "shf_1" } },
      body: { name: "Favourites" },
    });
    expect(component.shelves().find((s: { id: string }) => s.id === "shf_1").name).toBe(
      "Favourites",
    );
    expect(component.renamingId()).toBeNull();
    expect(component.renameError()).toBe("");
    expect(component.notice()).toBe('"To Read" is now called "Favourites".');
  });

  it("[AC-018] does not rename a shelf to a name already used by another shelf and reports it is taken", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(
      ok([
        { id: "shf_1", name: "To Read", bookCount: 0 },
        { id: "shf_2", name: "Favourites", bookCount: 0 },
      ]),
    );
    const patch = vi.spyOn(api, "PATCH");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    component.startRename(shelf);
    component.renameName.set("Favourites");
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(patch).not.toHaveBeenCalled();
    expect(component.shelves().find((s: { id: string }) => s.id === "shf_1").name).toBe("To Read");
    expect(component.renameError()).toBe('"Favourites" is taken by another of your shelves.');
  });

  it("[AC-018] reports the name is taken when the server rejects it as a duplicate", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    vi.spyOn(api, "PATCH").mockResolvedValue(fail(409, "SHELF_NAME_TAKEN", "Name is taken"));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    component.startRename(shelf);
    component.renameName.set("Favourites");
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(component.shelves().find((s: { id: string }) => s.id === "shf_1").name).toBe("To Read");
    expect(component.renameError()).toBe('"Favourites" is taken by another of your shelves.');
  });

  it("[AC-019] does not rename a shelf to an empty name and reports it is invalid", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    const patch = vi.spyOn(api, "PATCH");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    component.startRename(shelf);
    component.renameName.set("   ");
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(patch).not.toHaveBeenCalled();
    expect(component.shelves().find((s: { id: string }) => s.id === "shf_1").name).toBe("To Read");
    expect(component.renameError()).toBe("A shelf needs a name. Type one or cancel.");
  });

  it("[AC-019] does not rename a shelf to a name longer than 100 characters and reports it is invalid", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 0 }]));
    const patch = vi.spyOn(api, "PATCH");

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];
    const tooLong = "a".repeat(101);

    component.startRename(shelf);
    component.renameName.set(tooLong);
    await component.saveRename(shelf);
    await fixture.whenStable();

    expect(patch).not.toHaveBeenCalled();
    expect(component.shelves().find((s: { id: string }) => s.id === "shf_1").name).toBe("To Read");
    expect(component.renameError()).toBe("That name is 101 characters. Shelf names stop at 100.");
  });

  it("[AC-020] deletes a shelf that contains books, removing the shelf and all its books", async () => {
    vi.spyOn(api, "GET").mockResolvedValue(ok([{ id: "shf_1", name: "To Read", bookCount: 3 }]));
    vi.spyOn(api, "DELETE").mockResolvedValue(ok({}));

    const fixture = await setup();
    const el: HTMLElement = fixture.nativeElement;
    const deleteBtn = Array.from(el.querySelectorAll("button")).find(
      (b) => b.textContent?.trim() === "Delete",
    ) as HTMLButtonElement;
    deleteBtn.click();
    await fixture.whenStable();

    expect(el.textContent).toContain(
      'Delete "To Read" and the 3 books on it? This cannot be undone.',
    );

    const confirmBtn = Array.from(el.querySelectorAll("button")).find(
      (b) => b.textContent?.trim() === "Delete shelf",
    ) as HTMLButtonElement;
    confirmBtn.click();
    await fixture.whenStable();

    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    expect(api.DELETE).toHaveBeenCalledWith("/api/shelves/{shelfId}", {
      params: { path: { shelfId: "shf_1" } },
    });
    expect(component.shelves().length).toBe(0);
    expect(component.notice()).toBe('Shelf "To Read" and its 3 books are deleted.');
    expect(el.querySelector('[id="shelf-name"]')).toBeTruthy();
    expect(el.textContent).toContain("Your library has no shelves yet");
  });

  it("[AC-021] a deleted shelf and its books no longer appear when the shelves are viewed again", async () => {
    const get = vi.spyOn(api, "GET");
    get.mockResolvedValueOnce(ok([{ id: "shf_1", name: "To Read", bookCount: 3 }]));
    vi.spyOn(api, "DELETE").mockResolvedValue(ok({}));

    const fixture = await setup();
    const component = fixture.componentInstance as InstanceType<typeof Screen>;
    const shelf = component.shelves()[0];

    await component.deleteShelf(shelf);
    await fixture.whenStable();

    get.mockResolvedValueOnce(ok([]));
    await component.refresh();
    await fixture.whenStable();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? "";
    expect(component.shelves().length).toBe(0);
    expect(text).toContain("0 shelves");
    expect(text).toContain("Your library has no shelves yet");
  });

  it("[AC-006] ends the local session and returns to sign-in even if the sign-out call fails", async () => {
    setSessionToken(crypto.randomUUID());
    vi.spyOn(api, "GET").mockResolvedValue(ok([]));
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
