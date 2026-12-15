# Sakuga depth audit — pinned source 7528b254aad27dbb60273ad37961457139da6680
Source: https://github.com/finktheartist/sakuga-vfx/tree/7528b254aad27dbb60273ad37961457139da6680
Scope: 30 standalone registry entries; native UI, both skins; no unrelated fake application features.
The previous build was reviewed from its actual Android 13 Home screenshot and native source. Static screenshots cannot establish motion fidelity.

| Registry component | Yuno binding | Status in this revision |
|---|---|---|
| button | pressable, player and header | partial native; squash, wedges, puffs; no full ink inversion or original lettering |
| toggle | IosSwitch | exact upstream 43-frame sheet; native player; fallback |
| slider | video timeline | partial native; spring-follow, directional clouds |
| checkbox | speed remember, playlist selection, feature filters | new native crescents, drawn check, crystal chips |
| radio | filter choices | new native dot, wedges and puffs; immediate pane navigation may shorten effect |
| input | search | partial native caret dust and focus; other text fields pending |
| tabs | navigation | partial native spring and landing lines |
| progress | APK update sheet and real player loading | new native cloud edge, completion burst and indeterminate spinner; not original full storm sequence |
| rating | no existing 1–5 rating workflow | not applicable; do not turn binary like/dislike into rating |
| toast | player, queue, playlist sheets | new native smear, landing dust, shrink exit |
| tooltip | long-press/help labels | missing native port |
| dropzone | no import/drop workflow in Yuno | not applicable |
| command | search entry | native manga focus lines; no full palette, row cut or execute starburst yet |
| agent-status | no AI-agent workflow | not applicable |
| select | settings/popover menus | partial native slash; fan/closing smoke ring pending |
| pull-refresh | feed | existing elastic lens + new completion plumes; visual match pending |
| swipe-deck | Shorts pager | native edge ribbons tracking actual pager offset; original full card smear pending |
| stepper | playback speed numeric readout | new native afterimages; no standalone counter UI |
| copy | real video options copy-link action | new native shutter-style slashes and burst, English confirmation |
| accordion | video description | native spring unfold/close and paired wind ribbons; playlist creator pending |
| segmented | appearance and other choices | partial native afterimages and landing effect |
| composer | real comment composer | native caret crystals and send exhaust; actual post state remains authoritative |
| otp | no PIN workflow | not applicable |
| dialog | clear search history | new entry smear and crater dust, dismissal original Material |
| hold-button | hold for 2x speed | entry suction-style rays when 2x activates; anticipation and full shatter still pending |
| star-rating | no 5-star rating workflow | not applicable |
| notify-stack | queue clear | staggered row flight with exhaust ribbons; corkscrew and full notification stack pending |
| popover | real menu overlay | native cylindrical-style unfold and seam smoke; original frame match pending |
| sortable | playback queue | actual visible-row drag reorder + accessible up/down actions and active brackets; live sibling displacement, auto-scroll and original slam still pending |
| dial | playback speed ruler | new energy arc and sparks; not a full rotary dial |

All new effects are individually configurable, respect system reduced motion, and preserve real application callbacks. Do not claim complete original animation fidelity or full 30-component port from this table. Native equivalents are intentional adaptations, not verbatim web implementations (except toggle art).

## Regression and stress tests
- Production composables: 30 rounds × 4 touch interactions × 4 skin/theme combinations = 480 rapid selections. Manual clock overlaps animation lifetimes, verifies callback count and final state, and captures four screenshots. Test minimal/off path and 24 real search-field edits.
- Actual app: 3 Home/Library/search cycles per skin/theme = 12 cycles, real text input and pull gesture; screenshot captures of Home and search in each appearance. Existing first-run and live NewTube tests must pass first.
- Test fixture screenshots and accessibility/functional stress are not proof of original animation fidelity, performance on a physical phone, or absence of all jank. Original frame-by-frame reference comparisons, profiler/thermal tests, and the remaining ports are still required.

Gesture depth revision adds eight effect switches. The sortable queue commits one checked reorder at drop and cancels on queue changes. Full gesture-specific instrumentation, frame matching and physical-device testing are still outstanding; the inherited stress suite is not coverage for every new effect.
