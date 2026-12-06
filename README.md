# 🛒 Grocery Mart – User App
 
A Blinkit-style quick-commerce Android app for ordering groceries. Browse categories, search products, place orders with Cash on Delivery, and **track your order live** as the store updates its status.
 
This is the **customer app**. It works together with the [**Admin Grocery Mart**](https://github.com/JustAaryan/AdminGroceryMartApp.git ) app, and both sync in real time through one Firebase backend.
 
[📥 Download APK](https://github.com/JustAaryan/Grocery-Mart-app/releases/tag/v1.2.0) · [🧑‍💼 Admin App Repo](https://github.com/JustAaryan/AdminGroceryMartApp.git )
 

 
> ⚠️ **Note on product images and product add/update**
> Firebase Storage now requires the paid Blaze plan, which I haven't activated on my project. Because of this, **product images currently show an "error" placeholder** and **adding or updating products from the Admin app is disabled** in my hosted backend. The code and UI for these features are fully implemented. Everything built on **Firebase Realtime Database** (login, cart, checkout, orders, live status tracking, cancellations) works. To see product images yourself, connect your own Firebase project with Storage enabled (see [Firebase Setup](#-firebase-setup)).
 
---
 
## ✨ Features
 
- 📱 **Phone number login** with OTP verification (Firebase Authentication)
- 📍 **Location permission** for delivery
- 🏠 **Home screen** with search, "Top Picks", Live Discounts and Special Offers banners
- 🗂️ **Shop by category**: Vegetables & Fruits, Dairy, Chocolates, Cold Drinks, Instant & Frozen Food, Munchies, Tea & Beverages, Bakery, Dry Spices & Fruits, Fresh Meat, Baby Products, Pet Products and more
- 🔍 **Live product search**
- 🛍️ **Cart and checkout** with quantity controls, bill details (subtotal, delivery charge, grand total) and Cash on Delivery
- 🏡 **Delivery address** form with pin code, phone, state, district and landmark, plus an **Address Book** for secondary addresses
- 🚚 **Live order tracking**: a progress tracker (Ordered → Received → Dispatched → Delivered) that updates the moment the admin changes the status
- 📦 **Order history** with status badges, **edit address** and **cancel order**
- 👤 **Profile menu**: your orders, address book, log out
- 🌗 **Day and night mode** support
- 🔄 **Real-time sync**: stock changes, order status and cancellations are reflected instantly between the User and Admin apps
 
## 🛠 Tech Stack
 
| Layer          | Technology                                    |
|----------------|-----------------------------------------------|
| Language       | Kotlin                                        |
| UI             | XML layouts, Material Components              |
| Authentication | Firebase Authentication (Phone / OTP)         |
| Database       | Firebase Realtime Database                    |
| File storage   | Firebase Storage (product images)             |
| Image loading  | [Glide]                      |
| Architecture   | [MVVM ]         |
 
## 📸 Screenshots
 
### Login and onboarding
 
<table>
  <tr>
    <td align="center"><img src="assets/login.png" width="200"><br><sub>Login</sub></td>
    <td align="center"><img src="assets/otp.png" width="200"><br><sub>OTP verification</sub></td>
    <td align="center"><img src="assets/location.png" width="200"><br><sub>Location permission</sub></td>
  </tr>
</table>
 
### Browse, search and categories
 
<table>
  <tr>
    <td align="center"><img src="assets/home.png" width="200"><br><sub>Home</sub></td>
    <td align="center"><img src="assets/offers.png" width="200"><br><sub>Offers and categories</sub></td>
    <td align="center"><img src="assets/categories.png" width="200"><br><sub>Shop by category</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="assets/category-products.png" width="200"><br><sub>Category products</sub></td>
    <td align="center"><img src="assets/search.png" width="200"><br><sub>Search</sub></td>
    <td></td>
  </tr>
</table>
 
### Checkout and order tracking
 
<table>
  <tr>
    <td align="center"><img src="assets/checkout.png" width="200"><br><sub>Cart and bill details</sub></td>
    <td align="center"><img src="assets/address.png" width="200"><br><sub>Delivery address</sub></td>
    <td align="center"><img src="assets/order-placed.png" width="200"><br><sub>Order placed</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="assets/order-tracking.png" width="200"><br><sub>Order status tracker</sub></td>
    <td align="center"><img src="assets/orders.png" width="200"><br><sub>My orders</sub></td>
    <td align="center"><img src="assets/cancel-order.png" width="200"><br><sub>Cancel order</sub></td>
  </tr>
</table>
 
### Profile
 
<table>
  <tr>
    <td align="center"><img src="assets/profile.png" width="200"><br><sub>Profile menu</sub></td>
  </tr>
</table>
 
### 🌙 Night mode
<table>
  <tr>
    <td align="center"><img src="assets/home-dark.png" width="200"><br><sub>Home (dark)</sub></td>
    <td align="center"><img src="assets/orders-dark.png" width="200"><br><sub>Orders (dark)</sub></td>
  </tr>
</table>

 
## 🏗 How It Works
 
The User app and the Admin app are two separate Android apps that share **one Firebase project**. Realtime Database listeners push changes to both apps instantly, so no refresh is needed.
 
```
┌────────────────┐        ┌──────────────────────────┐        ┌────────────────┐
│    User App    │ ◄────► │  Firebase                │ ◄────► │   Admin App    │
│ browse, order, │        │  • Authentication (OTP)  │        │ stock, orders, │
│ track, cancel  │        │  • Realtime Database     │        │ status updates │
└────────────────┘        │  • Storage (images)      │        └────────────────┘
                          └──────────────────────────┘
```
 
**Example flow:** the user places an order → it appears in the Admin app immediately → the admin changes the status to *Dispatched* → the user's tracker updates live. If the user cancels, the admin sees *Cancelled* instantly.
 
## 🚀 Getting Started
 
### Prerequisites
- Android Studio (latest stable)
- A Firebase account
- Android 8.0+ device or emulator [adjust to your minSdk]
 
### Installation
 
```bash
git clone https://github.com/JustAaryan/Grocery-Mart-app.git 
```
 
Open the project in Android Studio, then set up Firebase below and run the app.
 
Or **install the APK directly** from the [Releases page](https://github.com/JustAaryan/Grocery-Mart-app/releases/tag/v1.2.0).
 
## 🔥 Firebase Setup
 
The `google-services.json` file is intentionally **not** included in this repository, so you must connect your own Firebase project.
 
1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. **Add an Android app** with this project's package name, then add your debug **SHA-1 and SHA-256** fingerprints (required for phone auth).
3. Download `google-services.json` and place it in the `app/` folder.
4. Enable **Authentication → Phone**. For testing, add a test phone number and code under *Phone → Phone numbers for testing*.
5. Create a **Realtime Database** and set secure rules for your data.
6. Enable **Storage** to load product images. This requires the Blaze plan.
7. Use the same Firebase project in the [Admin app]([ADMIN_REPO_URL]) so both apps share data.
 
### Database structure (example)
 
```
/products/{productId}   → title, price, weight, unit, stock, category, type, imageUrl
/orders/{orderId,userId}       → userId, items, address, total, status, timestamp
/users/{userId}         → phone, addresses
```
 
 
## 🧠 Challenges & What I Learned
 
- Designed a **two-app system** (customer and admin) around a single shared backend.
- Used **Realtime Database listeners** to build live order tracking and stock updates.
- Implemented **phone number authentication** with OTP.
- Handled cart state, quantity changes and order lifecycle states (ordered, received, dispatched, delivered, cancelled).
- Learned how **Firebase plan limits** (Storage requires Blaze) affect a deployed project, and documented the limitation openly.
 
## 🔮 Future Improvements
 
- Online payments (UPI / cards)
- Push notifications for order status changes
- Live delivery tracking on a map
- Wishlist and reorder
- Ratings and reviews for products
- Migrate UI to Jetpack Compose
 
## 👤 Author
 
**JustAaryan**
[LinkedIn]([LINKEDIN_URL]) · [Email]:aryan981396@gmail.com) · [Portfolio]([PORTFOLIO_URL])
 
