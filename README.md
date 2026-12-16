# CineFlix - Android Kotlin

## Cai dat
1. Mo thu muc CineFlix bang Android Studio (JDK 17, Android SDK 35, Gradle 8.9). Neu IDE yeu cau Gradle distribution, chon Gradle 8.9. Project chua kem wrapper binary.
2. Tao Firebase project tai https://console.firebase.google.com/ ; them Android app package `com.example.cineflix`.
3. Tai google-services.json va dat vao `app/google-services.json`. Khong dung file cua project khac.
4. Authentication > Sign-in method > bat Email/Password.
5. Firestore Database > Create database > Rules: dan noi dung firestore.rules va Publish. Khong dung test mode rules.
6. Sync Gradle, Run tren emulator hoac dien thoai co Internet.
7. Dang ky tai khoan trong app. Trong Firebase Console > Firestore > users > document UID cua tai khoan do, sua role tu user thanh admin. Dang xuat va dang nhap lai. Khong cho phep app client tu cap role admin.
8. Admin > Them phim. Nhap ten, mo ta, the loai, URL poster HTTPS va URL video MP4/HLS HTTPS co quyen su dung. Phim bo: tick Phim bo, luu, sau do Quan ly tap.
9. Build > Generate App Bundles or APKs > Generate APKs (ten menu co the khac theo phien ban IDE).

## Demo
Video thu nghiem Big Buck Bunny (Blender Foundation, CC BY 3.0): https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4 (URL ben ngoai, chua kiem tra kha dung).

## Kiem thu thu cong
- Dang ky, dang nhap, quen mat khau, dang xuat.
- User thuong khong thay quan tri va khong the ghi movies qua Firestore.
- Admin them/sua/xoa phim, them/sua/xoa tap; xoa tap truoc khi xoa phim bo.
- Tim kiem, yeu thich, lich su, phat video, thoat player va mo lai de tiep tuc.
- Hai tai khoan khong doc/ghi favorites/history cua nhau.

## Gioi han
MVP chua build/test trong Android SDK; can Firebase cua ban. UI dung XML khung va Kotlin tao view dong, chua MVVM/RecyclerView. The loai la truong text, chua CRUD the loai rieng. Chua co danh gia, banner rieng, avatar upload, Firebase Storage, DRM, offline download, thong ke luot xem. Tim kiem tai danh sach phim ve client, phu hop catalog nho. URL video khong duoc bao ve bang DRM. Lich su luu khi thoat player, khong dam bao khi app bi kill dot ngot. Admin chi xem danh sach user, cap quyen qua console.
