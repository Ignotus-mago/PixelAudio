# Processing example ports

When porting a Java example under `src/net/paulhertz/pixelaudio/example` to a Processing sketch under `examples`:

- Remove HTML markup from all `.pde` comments. Preserve the text and structure using blank lines, plain-text headings, and bullets or numbering. Keep useful link destinations as plain URLs.
- Keep method Javadoc comments and their tags, including `@param`, `@return`, `@throws`, `{@link ...}`, and `{@code ...}`. Convert any HTML within those comments to plain-text layout.
- In sketch-level introductions and other top-level overview comments, turn `{@link ...}` and `{@code ...}` into plain text. Keep the identifier or link label.
- Generate published Javadocs from the `.java` sources only. Leave Java-side Javadoc formatting intact when porting to Processing.
- Keep `settings()`, `setup()`, `draw()`, Processing mouse and key callbacks, `parseKey()` when used, and `showHelp()` in the main sketch tab. Keep related helpers in the existing tabs.
