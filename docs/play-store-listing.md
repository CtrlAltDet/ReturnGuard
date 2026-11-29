# Google Play listing draft

## App name
ReturnGuard: Receipt Tracker

## Short description
Track receipts and return deadlines before your refund window closes.

## Full description
Never lose track of another return deadline. ReturnGuard helps you organize purchases, attach receipt photos, see upcoming deadlines, and receive reminders before your return window expires.

- Organize receipts and purchase details
- Track return deadlines with countdowns
- Get reminders for approaching deadlines
- See the value of purchases still within their return window
- Mark purchases as returned
- Store receipt records locally

Retailer policies vary. Enter and verify your actual return deadline. Notifications may be delayed by Android battery settings. ReturnGuard cannot guarantee refunds.

## Category
Shopping

## Proposed premium products (not implemented)
- returnguard_monthly: $3.99/month
- returnguard_annual: $29.99/year
- returnguard_lifetime: $49.99 one-time

## Release checklist
- Verify CI compilation and lint
- Install APK and test receipt CRUD, photo persistence, date selection, notification permissions and reminders
- Test rotation, process recreation and Android versions
- Implement and test Google Play Billing and entitlements before advertising paid features
- Complete privacy policy with contact details and publish accessible URL
- Verify current Play Console target API, testing, data safety and billing requirements
- Generate upload key securely; never commit credentials
- Sign AAB and upload to internal testing
- Prepare actual screenshots, feature graphic and store icon
