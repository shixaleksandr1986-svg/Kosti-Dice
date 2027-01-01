import { describe, expect, it } from "vitest";
import { getRetroTitle } from "./retro";

describe("getRetroTitle", () => {
  it("uses the supplied name in the 80s intro", () => {
    expect(getRetroTitle("Александр")).toBe("АЛЕКСАНДР");
  });

  it("falls back to the default title when the name is blank", () => {
    expect(getRetroTitle("   ")).toBe("ГЕРОЙ 80-Х");
  });
});
