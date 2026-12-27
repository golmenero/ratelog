# Ratelog - Changelog

All notable changes to this project will be documented in this file.

## Unreleased
### ➕ Added
### ⚡ Changed
### 🔧 Fixed

## Release v2.8.0
### ➕ Added
- New alerts system.
### ⚡ Changed
- Restructured the followed users list.
### 🔧 Fixed

## Release v2.7.0
### ➕ Added
### ⚡ Changed
- All feed posts (community and profile), including those without review text, are now clickable and open the review detail modal.
### 🔧 Fixed
- Premieres now list without taking into account already reviewed media.

## Release v2.6.0
### ➕ Added
- The tops (movies and TV shows) can now be filtered by release year.
### ⚡ Changed
- Refactor of the feed.
- Refactor of the profile.
- Redesigned the review detail modal: the media title is now shown on top with the user, and the review title and text below it.
### 🔧 Fixed
- The review detail modal now shows the media title, the user, the season, the review title and text, and the date; it was opening empty.
- Links inside a feed post (media title, user) are no longer blocked by the review detail modal trigger.

## Release v2.5.0
### ➕ Added
- TV show details now show the number of episodes of each season and include a control to keep track of the next episode to watch.
### ⚡ Changed
- The metadata sync job now only refreshes the movies and TV shows that still need it, instead of refreshing the whole catalog every day.
- The rating interface on the media detail pages has been reworked.
### 🔧 Fixed
- Translations are now updated instead of duplicated when a movie or a TV show is synced again.

## Release v2.4.0
### ➕ Added
- Ratings can now be edited (movies and TV show seasons): an edit icon next to delete opens the rating modal prefilled with the current scores and review, and saving updates the existing rating.
- A confirmation modal is now shown before deleting a rating.
- A confirmation modal is now shown before deleting a list.
### ⚡ Changed
- Typography now uses the Crimson Pro font, replacing the previous Sentient font. H1 and H2 use Bold, the remaining headings use SemiBold.
- Modified modal structure to be common and unified.
- Redesigned list items in "Add to list" modal and profile: lists are now shown as bordered, transparent rows instead of primary buttons/card links.
- Include logged user reviews in the community feed
### 🔧 Fixed

## Release v2.3.1
### ➕ Added
### ⚡ Changed
### 🔧 Fixed
- The release workflow no longer deletes untagged container versions from the registry.

## Release v2.3.0
### ➕ Added
### ⚡ Changed
- Simplify user edition (unify edit from own profile and edit from configuration).
- The password policy has been removed: no minimum length nor complexity requirements anymore.
### 🔧 Fixed
- Do not delete old tags of the app on release

## Release v2.2.0
### ➕ Added
### ⚡ Changed
- The create list modal button now reads "Create" instead of "Create List".
### 🔧 Fixed
- The "Add to list" modal now opens on movie details; a duplicated script block was aborting the page script and leaving the button without its click handler.
- Creating a list with an invalid name no longer returns a 404; the profile page is now shown with the error message.

## Release v2.1.1
### ➕ Added
### ⚡ Changed
### 🔧 Fixed
- The top logo is no longer shown on mobile devices; the bottom navigation bar already provides home access.

## Release v2.1.0
### ➕ Added
- New bottom navigation bar for mobile devices, with quick access to Movies, TV Shows, Home and Community, plus a settings sheet for profile, configuration and logout.
### ⚡ Changed
- Typography now uses the self-hosted Sentient font, replacing the previous Inter and Newsreader combination.
### 🔧 Fixed
- Respect aspect ratio

## Release v2.0.3
### ➕ Added
### ⚡ Changed
### 🔧 Fixed
- Fixed layout on ranked movie

## Release v2.0.2
### ➕ Added
- Media detail (movies and TV shows) now displays "where to watch" providers.
### ⚡ Changed
- Updated project dependencies.
- Updated image sizing and overall detail on media detail views.
### 🔧 Fixed

## Release v2.0.1
### 🔧 Fixed
- Fixed encoding corruption on some translations.
- Recover responsiveness on top views
- Rating modals now have proper category translations

## Release v2.0.0
### ➕ Added
- Add trending row on homepage
- New administrator account
- Introduced user permissions
- TMDB API key can now be configured from Configuración > General (stored in `general_config`).
- Display warning message if TMDB api key is not configured
### ⚡ Changed
- Removed traditional user registration
- TMDB API key is no longer configured via the `TMDB_API_KEY` environment variable; it is persisted as a general configuration entry and edited from the admin UI. The variable is still read on startup as a one-shot seed into `general_config` so existing setups do not break.
### 🔧 Fixed
- Fixed incorrect encoding on i18n messages

## Release v1.7.0
### ➕ Added
### ⚡ Changed
- New rating display front end
### 🔧 Fixed
- Ratings now go from 0 to 10 (instead of 1 to 10)

## Release v1.6.3
### ➕ Added
- Added general config persistence
### ⚡ Changed
- Remember-me key is no longer regenerated on every application startup.
### 🔧 Fixed

## Release v1.6.2
### ➕ Added
### ⚡ Changed
- Styling of dates and community section
### 🔧 Fixed

## Release v1.6.1
### ➕ Added
### ⚡ Changed
- Styling of cards on community and profile sections
### 🔧 Fixed

## Release v1.6.0
### ➕ Added
### ⚡ Changed
- Redesigned premieres feed: unified into a single "Premieres" section with new card layout (date on left, title on right)
- Premiere cards now have horizontal gradient backgrounds: green for released, orange for upcoming, default for pending
- TV show season format changed from "Season 1" to "T1" in premiere cards
### 🔧 Fixed

## Release v1.5.0
### ➕ Added
- PWA installation guide modal on login page with iOS and Android instructions
### ⚡ Changed
- Removed `REMEMBER_ME_KEY` env var requirement. The key is now auto-generated at startup.
- Upgraded PostgreSQL to version 18.
### 🔧 Fixed

## Release v1.4.0
### ⚡ Changed
- Update Readme

## Release v1.3.0
### ➕ Added
- Custom lists feature: create, edit and delete personal lists
- Add and remove movies/TV shows from lists
- Public/private list visibility
- List detail view with poster grid
- Add to list modal from movie/TV show detail pages
- Empty state messages for all views (lists, search, community, profile)
### ⚡ Changed
- Unified empty state styling with consistent CSS class
- Optimized list repositories and queries
- Improved empty state messages to be more generic

## Release v1.2.0
### ➕ Added
- Filter tops by rating category (Directing, Cinematography, Acting, Soundtrack, Screenplay)
- Import ratings from Letterboxd CSV export
### 🔧 Fixed
- Minor generic warning fixes

## Release v1.1.17
### ⚡ Changed
- Adjustments on release skill

## Release v1.1.16
### ⚡ Changed
- Adjustments on release skill

## Release v1.1.15
### ➕ Added
- Add skill for release
### ⚡ Changed
- Disable maven wrapper unneeded

## Release v1.1.14
### ➕ Added
- Added media type dependant search filters
- Added infinite load on search query

## Release v1.1.13
### ➕ Added
- New metadataLang for split language between system and metadata

## Release v1.1.12
### ➕ Added
- I18N on movie and shows metadata

## Release v1.1.9
### ➕ Added
- New loader animation
### ⚡ Changed
- Refactor of detail and other views

## Release v1.1.9
### 🔧 Fixed
- Fix bug on imports

## Release v1.1.8
### ➕ Added
### ⚡ Changed
- Unify followed users use case with community use case
### 🔧 Fixed
- Fix contracts in community handler and controller

## Release v1.1.7
### ➕ Added
- Optimizations on Community tabs. Rework of front
- Optimizations on Profile tabs. Rework of front
### ⚡ Changed
- Infere season on rating modal
### 🔧 Fixed
- Fixed tag styling

## Release v1.1.6
_2026-06-29_
### ⚡ Changed
- Increment responsivity on top view

## Release v1.1.5
_2026-06-21_
### ⚡ Changed
- Major rework on community and profile sections
- Minor rework on search cards

## Release v1.1.4
_2026-06-21_
### ➕ Added
- Added translations for de, fr, it, ja, pt, ru and zh;

## Release v1.1.3
_2026-06-20_
### ➕ Added
- Persist season ratings on DB for feed inference
- Load more pagination on feed and profile sections
### ⚡ Changed
- Now the env var REMEMBER_ME_KEY is not mandatory anymore. If the key is not set, remember me will be disabled.
### 🔧 Fixed
- Fixed some styling of titles on premiere cards and titles

## Release v1.1.2
_2026-06-20_
### 🔧 Fixed
- Fixed tests on CommunityHandler


## Release v1.1.1
_2026-06-20_
### ⚡ Changed
- New UX design of Community and Profile sections
- Unified styling for cards and other minor components


## Release v1.1.0 
_2026-06-20_
### ⚠️ Breaking
The REMEMBER_ME_KEY environment variable is now required. The application will not start without it. See .env.example and README.md for details.
### ➕ Added
- CSRF validation for forms.
- Rate limiter for TMDB requests.
- Dynamic rememberMeKey from environment.
### ⚡ Changed
- Moved format validations to VOs.
- Optimized lang and locale handling.
- Repackage on user use cases.
- Make all handlers transactional.
- Calculated rank on query level.
- Resolved N+1 problem on users.
### 🔧 Fixed
- Added missing translations.
- Protect exceptions on Generic global exceptions handler.
- NPE on tops.