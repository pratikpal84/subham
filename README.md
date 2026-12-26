# Shubham Laundry 1.0
Offline billing app (Kotlin, Compose, Room).

## Build
GitHub: push these files, open Actions > Build APK, download "apk". Or Android Studio (JDK 17): Build > Generate APK.
Keep app/test.keystore and the repository private. Updates must be signed with this same key.

## Backup and restore
More > Back up now, and store the file off the phone. More > Restore backup replaces all data.
Shop details (address, phone, GSTIN, prefix) are not in the backup; type them again.

## Database
Customer(id, name, mobile*, address) | Service(id, name, pricePaise, active)
Invoice(id, number*, customerId, createdAt, dueAt, instructions, status, subtotal, discount, tax, total)
Item(id, invoiceId, name, qtyMilli, unitPaise, totalPaise) | Payment(id, invoiceId, amount, method, paidAt)
Counter(prefix, last)     * unique; money in paise

## Testing
Unit tests cover calculations and formatting (app/src/test). Screens, database, PDF and backup need testing on a phone.

## Not included
Invoice item editing, direct printing, logo upload or logo on PDF, theme choice, custom payment methods, GST/discount on New Order.
