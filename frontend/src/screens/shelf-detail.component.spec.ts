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
});
