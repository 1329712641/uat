# Active Frontend Map

## Use These Files

The active frontend entrypoints now use `*Page.vue` files.

- Login: `src/views/login/LoginPage.vue`
- Layout: `src/views/layout/LayoutPage.vue`
- Project dashboard: `src/views/dashboard/ProjectDashboardPage.vue`
- Global dashboard: `src/views/dashboard/GlobalDashboardPage.vue`
- Projects: `src/views/project/*Page.vue`
- Test cases: `src/views/testcase/*Page.vue`
- Test plans: `src/views/testplan/*Page.vue`
- Feedback: `src/views/feedback/*Page.vue`
- Issues: `src/views/issue/*Page.vue`
- Admin: `src/views/admin/*Page.vue`

## Legacy Files

The older `*View.vue` files are retained only as historical snapshots.

- Do not add new imports to `*View.vue`.
- Do not wire routes to `*View.vue`.
- When updating UI behavior, change the matching `*Page.vue` file instead.
