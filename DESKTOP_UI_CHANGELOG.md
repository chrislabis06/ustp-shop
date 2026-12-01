# Tatak.Swap Desktop UI Changelog

## UI responsiveness and visual polish

- **Shared shell and theme:** Consolidated the desktop palette, typography, buttons, inputs, cards, focus states, and thin scrollbars into `src/main/resources/css/theme.css`; removed the previous duplicated `styles.css` rules. Added 900 × 600 minimum stage sizing and compact/medium/wide scene breakpoints.
- **Landing / hero:** Applied the amber browse action, dark image overlay, readable responsive title, centered content, image clipping, collapsible navigation, and smooth scrolling to named sections.
- **About:** Left-aligned body copy, constrained text width, consistent card padding, and added visual stat tiles to balance the layout.
- **Campus services:** Changed the section to a light background with accessible navy heading/subtitle, equal TilePane cards, consistent alignment/shadows, and a one-column narrow layout.
- **Contact:** Replaced the wrapping columns with responsive 50/50 GridPane columns that stack at narrow widths; restyled the message area and submit button; added inline required/email errors, send confirmation, and clickable email/Instagram links.
- **Sign-in / registration:** Put the back action and heading in a separate top row, styled both submit actions consistently, made the form side scrollable, and kept the cover image clipped to its panel.
- **Marketplace:** Added logo/menu handling and active Browse state, centered the listing area, wrapped listing cards, separated title and price, and styled image placeholders and category/favorite overlays.
- **Other screens:** Shared responsive container, typography, input, card, scroll, and data-table styling continues to apply to listing details/forms, account, messages, and admin views without changing their services or business operations.

## Responsiveness checklist

Try window sizes 1920 × 1080, 1366 × 768, 1024 × 700, and 800 × 600. At each size, verify:

- Landing sections scroll vertically; nav menu works when links no longer fit; section links land on About, Services, and Contact.
- Service cards remain equal-height/aligned; contact columns stack as needed; form errors remain directly below their fields.
- Auth content scrolls vertically when its card is taller than the viewport; Back to home does not overlap the heading.
- Marketplace cards wrap without horizontal scrolling; filters wrap; title, price, location, and seller remain separate.
- Listing detail, new listing, account, messages/chat, and admin remain reachable by vertical scrolling and controls do not overlap.

The stage enforces a 900 × 600 minimum usable size; the 800 × 600 check therefore also requires verifying that the operating system constrains/resizes the window gracefully on a display smaller than the minimum.
