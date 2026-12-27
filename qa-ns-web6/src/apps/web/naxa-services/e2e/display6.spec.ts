import { test, expect } from "@playwright/test";
import fs from 'node:fs';
test("Services immersive layout and pause", async ({page}) => {
  await page.goto("/");
  await page.locator(".auth-form").waitFor();
  fs.mkdirSync("layout",{recursive:true});
  for(const [width,height] of [[320,680],[390,844],[844,390],[768,1024],[1024,768],[1440,900]]) {
    await page.setViewportSize({width,height});
    await page.locator(".auth-theme-toggle").click();
    await expect(page.locator(".auth-form")).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(width+1);
    await page.screenshot({path:"layout/"+width+".png",fullPage:true});
    console.log("LAYOUT",width,height);
  }
  await page.locator(".photo-toggle").click();
  await expect(page.locator(".photo-toggle")).toHaveAttribute("aria-pressed","true");
  const el=page.getByTestId("auth-photos"), before=await el.getAttribute("data-photo-index");
  await page.waitForTimeout(4300);
  await expect(el).toHaveAttribute("data-photo-index",before!);
  await page.emulateMedia({reducedMotion:"reduce"});
  await expect(page.locator(".photo-toggle")).toBeHidden();
});