# Legacy Views

The `*View.vue` files now live under `src/views/_legacy/` and are kept only for reference.

Active routing now points to the corresponding `*Page.vue` files instead.

Do not import the following legacy files into active code:

- `_legacy/admin/JiraConfigView.vue`
- `_legacy/admin/UserManageView.vue`
- `_legacy/dashboard/GlobalDashboardView.vue`
- `_legacy/dashboard/ProjectDashboardView.vue`
- `_legacy/feedback/FeedbackListView.vue`
- `_legacy/feedback/FeedbackSubmitView.vue`
- `_legacy/issue/IssueDetailView.vue`
- `_legacy/issue/IssueListView.vue`
- `_legacy/layout/LayoutView.vue`
- `_legacy/login/LoginView.vue`
- `_legacy/project/ProjectCreateView.vue`
- `_legacy/project/ProjectDetailView.vue`
- `_legacy/project/ProjectListView.vue`
- `_legacy/testcase/TestCaseFormView.vue`
- `_legacy/testcase/TestCaseListView.vue`
- `_legacy/testplan/TestExecutionView.vue`
- `_legacy/testplan/TestPlanCreateView.vue`
- `_legacy/testplan/TestPlanListView.vue`

When editing or extending the frontend, use the `*Page.vue` files and the `*Page.vue` helper components.
