# Repairs to pocket cards

One line per repaired pocket: `Pnnn.nn | weak check / missing file / wrong fact | was: ... | now: ...`

P001.03 | missing file | was: tools/one.ts and its test only | now: include package.json to point the installed script at the checked CLI after merging the 3D branch.

P002.08 | missing file | was: selector and one app suite | now: include test/tools/which-tests.test.ts to keep existing CLI expectations aligned with the combined source check.

P003.16 | missing file | was: types and type cases only | now: include test/app/navigation.test.ts to construct new mission fixtures instead of assigning to the fixed blizzard modifier.

P006.24 | missing file | was: selector and validation test only | now: include test/tools/which-tests.test.ts because its full list for a staged mission file must include validation.

P010.23 | missing file | was: the checker only | now: include src/web/valley.ts and src/platform/valleySurface.ts to move the 3D canvas, resize and accessibility APIs behind the platform boundary.
