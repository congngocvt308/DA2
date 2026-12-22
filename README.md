# Alarm: báo thức Android có chống giả mạo khuôn mặt khi thiếu sáng

Alarm là ứng dụng báo thức Android. Muốn tắt chuông, người dùng phải vượt qua một thử thách: giải trắc nghiệm, quét mã QR hoặc mở mắt cười trước camera. Phần AI của dự án nằm ở **thử thách nụ cười**. Một CNN nhẹ chạy ngay trên điện thoại kiểm tra xem khuôn mặt trước camera là người thật hay chỉ là ảnh in hoặc ảnh trên màn hình, kể cả khi phòng còn tối.

---

## 1. Bài toán

**Vấn đề.** Bản đầu của thử thách nụ cười chỉ dùng ML Kit Face Detection để đọc xác suất cười và mở mắt. Chỉ cần đưa một tấm ảnh đang cười (in ra giấy hoặc mở trên điện thoại khác) ra trước camera là tắt được chuông mà không phải ra khỏi giường. Báo thức lại thường reo khi phòng còn tối. Ảnh lúc đó tối và nhiễu, nên các mô hình chống giả mạo (Face Anti-Spoofing, FAS) cũng kém đi.

**Mục tiêu.**
1. Đo xem các CNN nhẹ cho FAS kém đi bao nhiêu khi thiếu sáng.
2. Tìm một mô hình giảm được lỗi khi thiếu sáng so với mô hình nền MobileFaceNet.
3. Chạy được thời gian thực trên điện thoại tầm trung: dưới 50 ms/ảnh, tệp mô hình dưới 5 MB.

**Phạm vi.**
- Có xét: tấn công 2D (ảnh in; ảnh hoặc video phát lại trên màn hình), camera trước RGB, ánh sáng từ bình thường đến thiếu sáng.
- Không xét: mặt nạ 3D, deepfake bơm thẳng vào luồng camera, cảm biến hồng ngoại hoặc độ sâu.

## 2. Dữ liệu

**Nguồn.** [CelebA-Spoof](https://github.com/ZhangYuanhan-AI/CelebA-Spoof) (Zhang và cộng sự, ECCV 2020): 625.537 ảnh của 10.177 người, 10 loại tấn công. Dự án dùng phân chia chính thức `intra_test`.

**Quyền sử dụng.** CelebA-Spoof chỉ được dùng cho nghiên cứu phi thương mại, theo thỏa thuận của nhóm tác giả. Repo này **không** chứa ảnh nào của bộ dữ liệu. Ai muốn chạy lại cần tự xin quyền tải.

**Xử lý.**
1. Giữ 7 loại mẫu: người thật, 3 loại in (A4, Photo, Poster) và 3 loại phát lại (Phone, PC, Pad). Mỗi người lấy ngẫu nhiên tối đa 4 ảnh thật và 4 ảnh giả.
2. Cắt mặt từ khung có sẵn: lấy ô vuông cạnh 1,2 × cạnh khung mặt, rồi thu về 128 × 128.
3. Bỏ ảnh có điểm tin cậy của khung dưới 0,5 hoặc khung rộng dưới 30 px. Sau bước này còn 57.565 ảnh.
4. Chia theo **người**, nên không người nào có mặt ở hai tập:

| Tập | Số người | Ảnh thật | Ảnh giả | Dùng để |
|---|---:|---:|---:|---|
| train | 6.147 | 23.872 | 14.825 | Huấn luyện |
| val | 1.363 | 5.292 | 3.283 | Chọn checkpoint và ngưỡng |
| Held-out | 682 | 2.641 | 1.621 | Kiểm thử, cùng nguồn với val |
| Official | 1.000 | 3.893 | 2.138 | Kiểm thử, tập test chính thức của CelebA-Spoof |

**Mô phỏng thiếu sáng.** Mỗi ảnh x ∈ [0, 1] được làm tối bằng `clip(s · x^γ + ε)`, trong đó γ ~ U(1,5; 3,0), s ~ U(0,4; 0,9) và nhiễu ε ~ N(0, σ²) với σ ~ U(0,005; 0,04). Trên tập val, độ sáng trung bình của ảnh thật giảm từ 109,9 xuống 40,9 (thang 0–255). Khi đánh giá, tham số làm tối của từng ảnh được sinh từ seed cố định, nên mọi mô hình được chấm trên cùng một bộ ảnh tối.

## 3. Phương pháp

**Mô hình nền.** Có ba ứng viên nhẹ, mỗi mô hình dưới 1,5 triệu tham số: MobileFaceNet, MiniFASNetV2 và MobileNetV3-Small. MobileFaceNet có ACER thấp và ổn định nhất nên được chọn làm nền (xem RQ1 ở dưới).

**RIC-MobileFaceNet.** Đây là MobileFaceNet gắn thêm ba khối có sẵn, tổng cộng thêm 50,27 nghìn tham số:

| Khối | Đặt ở đâu | Lý do chọn |
|---|---|---|
| **R**ep-CDC (tích chập vi phân trung tâm, tái tham số hoá) | Lớp tích chập đầu tiên | Bắt chênh lệch cục bộ của bề mặt (vân giấy in, moiré màn hình). Khi xuất mô hình, khối này được gộp lại thành một tích chập 3×3 thường nên không làm chậm thêm. |
| **I**BN (Instance + Batch Norm) | Hai lớp chuẩn hoá 64 kênh đầu tiên | IN chuẩn hoá theo thống kê của chính ảnh, nên bù được một phần việc ảnh bị tối đi và giảm tương phản. |
| **C**oordinate Attention | Trước lớp GDConv | Chú ý theo vị trí, giá rẻ trên mobile. |

**Huấn luyện.** Hàm mất mát là entropy chéo có trọng số nghịch với tần suất lớp. Bộ tối ưu AdamW (lr 1e-3, weight decay 1e-4) với lịch cosine, 44 epoch, batch 128, mixed precision, chạy trên Kaggle T4. Ảnh huấn luyện được làm tối ngẫu nhiên bằng đúng phép biến đổi ở trên. Mỗi cấu hình chạy 3 seed (42, 43, 44).

**Chọn checkpoint.** Ứng với mỗi epoch, đặt ngưỡng τ trên ảnh val thường sao cho BPCER = 5%, rồi giữ checkpoint có `J = ½·ACER(val thường) + ½·ACER(val tối)` nhỏ nhất. Mô hình MobileFaceNet cũng được huấn luyện lại với đúng cách chọn này để so sánh công bằng, tức hai bên chỉ khác nhau ở kiến trúc.

**Trong ứng dụng.** Quy trình chạy hai luồng, nên camera không phải chờ mô hình:
- **Luồng camera:** ML Kit chạy trên từng khung hình. Chỉ khi mắt mở và miệng cười, khung đó mới được gửi đi chấm.
- **Luồng nền:** cắt vùng mặt, chạy RIC-MobileFaceNet (TFLite FP32 qua LiteRT + XNNPACK), lấy trung bình 5 lần chấm gần nhất (cần ít nhất 3 lần) rồi so với τ.

Thử thách chỉ được tính khi kết luận là người thật và lần chấm gần nhất cách hiện tại không quá 1 giây.

## 4. Thiết lập thực nghiệm

- **Hai điều kiện:** thường (ảnh gốc) và tối (ảnh đã qua phép làm tối cố định).
- **Chỉ số:**
  - APCER: tỉ lệ ảnh giả bị nhận là thật.
  - BPCER: tỉ lệ người thật bị từ chối.
  - ACER = (APCER + BPCER) / 2.
  - AUC.
- **Ngưỡng:** chọn một lần trên val thường tại BPCER = 5%, rồi giữ nguyên cho điều kiện tối và cho cả hai tập kiểm thử.
- **Báo cáo:** trung bình ± độ lệch chuẩn của 3 seed. Một chênh lệch chỉ được coi là rõ khi nó lớn hơn độ lệch chuẩn của cả hai bên và cùng chiều trên cả Held-out lẫn Official.
- **Thiết bị đo:** realme narzo 50 (MediaTek Helio G96, Android 13), TFLite 4 luồng, XNNPACK.

## 5. Kết quả

**RQ1: thiếu sáng làm các mô hình nhẹ kém đi bao nhiêu?** Ở cả ba mô hình, ACER khi tối tăng 1,7–2,7 lần. MobileFaceNet sai chủ yếu ở phía người thật: BPCER trên Held-out tăng từ 4,58% lên 10,63%.

| ACER (%) | Held-out thường | Held-out tối | Official thường | Official tối |
|---|---:|---:|---:|---:|
| MiniFASNetV2 | 4,26 ± 0,48 | 11,56 ± 2,31 | 8,76 ± 1,28 | 17,97 ± 4,46 |
| MobileNetV3-Small | 5,22 ± 0,31 | 12,37 ± 6,26 | 10,21 ± 0,51 | 18,26 ± 7,06 |
| MobileFaceNet | **3,59 ± 0,13** | **7,22 ± 1,02** | **6,92 ± 0,12** | **11,67 ± 0,84** |

**RQ2: RIC-MobileFaceNet có giảm lỗi khi tối không?** Có, trên cả hai tập kiểm thử.

| Mô hình | Held-out ACER tối | Held-out BPCER tối | Held-out APCER tối | Official ACER tối | Official BPCER tối | Official APCER tối |
|---|---:|---:|---:|---:|---:|---:|
| MobileFaceNet (gốc) | 7,22 ± 1,02 | 10,63 | **3,81** | 11,67 ± 0,84 | 14,44 | **8,89** |
| MobileFaceNet (chọn theo J) | 6,34 ± 0,42 | 8,38 | 4,30 | 10,87 ± 0,07 | 11,94 | 9,81 |
| **RIC-MobileFaceNet** | **5,59 ± 0,53** | **5,34** | 5,85 | **9,70 ± 0,44** | **8,12** | 11,27 |

- So với MobileFaceNet gốc, ACER khi tối giảm 1,6 điểm trên Held-out và 2,0 điểm trên Official.
- So với MobileFaceNet chọn checkpoint theo cùng cách, chênh lệch nhỏ hơn: 0,75 và 1,17 điểm.
- Mức giảm đến từ BPCER, còn APCER tăng lên. Nói cách khác, mô hình giữ được nhiều người thật hơn chứ không chặn ảnh giả tốt hơn.

**RQ3: lợi ích đến từ đâu?**
- Khi ảnh bị làm tối, điểm p_live của người thật gần như không tụt: giảm 0,30 điểm %, so với 2,49 điểm % ở MobileFaceNet gốc (Held-out).
- Trên val, cosine giữa véc-tơ nhúng của cùng một ảnh trước và sau khi làm tối tăng từ 0,815 lên 0,926.
- Bỏ từng khối trên val: chỉ bỏ IBN làm kết quả xấu đi rõ (ACER tối từ 5,33% lên 6,22%). Ảnh hưởng của CA và Rep-CDC còn nhỏ hơn mức dao động giữa các seed.

**RQ4: chạy trên điện thoại tốn bao nhiêu?**

| Mô hình (FP32) | Tham số | Tệp | ms/ảnh |
|---|---:|---:|---:|
| MobileFaceNet | 1,01 M | 4,13 MB | 10,65 |
| **RIC-MobileFaceNet** | 1,06 M | 4,33 MB | 14,04 |

- RIC-MobileFaceNet đạt cả hai ràng buộc (dưới 50 ms, dưới 5 MB).
- Số phép nhân–cộng (MAC) chỉ tăng 0,17%, nhưng thời gian chạy tăng 32%. Vì vậy MAC không đủ để ước lượng tốc độ trên điện thoại.
- Lượng tử hoá INT8 toàn phần làm hỏng mô hình (AUC tối trên val còn khoảng 0,78), nguyên nhân chính là các lớp IN. Giữ IBN và CA ở số thực thì khôi phục được độ chính xác và chạy nhanh hơn FP32 khoảng 15%. Cấu hình này mới đo trên val với 1 seed, nên app vẫn dùng bản FP32.

**Trong ứng dụng** (cùng máy, phòng sáng):
- Một lần chấm mất khoảng 51 ms (trung vị), camera vẫn giữ khoảng 21 khung/giây.
- Với mặt thật, kết luận đầu tiên có sau 286 ms (trung vị).
- Cả 4 lượt thử bằng ảnh phát lại trên điện thoại khác đều bị chặn.

## 6. Hạn chế

- **Thiếu sáng là mô phỏng.** Phép làm tối chưa được so trực tiếp với ảnh chụp trong phòng tối thật.
- **Đánh đổi APCER.** Khi tối, mô hình để lọt ảnh giả nhiều hơn MobileFaceNet gốc (Held-out: 5,85% so với 3,81%).
- **Ít seed.** Mức hơn so với MobileFaceNet chọn theo J nhất quán về chiều, nhưng chỉ có 3 seed. Trên Held-out, chênh lệch này gần bằng độ lệch chuẩn.
- **Ngoài miền dữ liệu kém.** Trên LCC-FASD, mọi mô hình đều cho kết quả kém.
- **Thử nghiệm trong app còn nhỏ.** Mới có 10 lượt mặt thật và 4 lượt phát lại, trên một máy, trong phòng sáng.
- **Hướng tiếp theo:**
  - Đánh giá cấu hình INT8 giữ IBN và CA trên cả hai tập kiểm thử với 3 seed.
  - Thử huấn luyện có lượng tử hoá (QAT).
  - Huấn luyện trên nhiều nguồn dữ liệu để chịu được ngoài miền tốt hơn.

## 7. Demo

<!-- TODO: thêm ảnh chụp màn hình hoặc video demo thử thách nụ cười (mặt thật và ảnh phát lại) -->
Chưa có video demo. Có thể tự build APK theo mục 8 để thử.

## 8. Cài đặt và chạy

**Yêu cầu:**
- Android Studio bản mới, JDK 17 (dùng JBR đi kèm Android Studio).
- Thiết bị Android 8.0 trở lên (minSdk 26, targetSdk 36). Nên dùng máy thật để thử camera và báo thức.

```bash
./gradlew :app:assembleDebug      # build APK debug
./gradlew :app:installDebug       # cài lên máy đang kết nối
./gradlew :app:testDebugUnitTest  # chạy unit test
```

**Máy chủ AI (tuỳ chọn).** Tính năng sinh câu hỏi từ tài liệu gọi tới một máy chủ trong mạng nội bộ. Địa chỉ đặt ở `NetworkConfig.AI_BASE_URL` (`core/network/NetworkModule.kt`). Các tính năng khác, kể cả chống giả mạo, chạy hoàn toàn trên máy, không cần mạng.

**Các thử thách tắt chuông:**

| Thử thách | Cách hoạt động |
|---|---|
| Giải trắc nghiệm | Câu hỏi theo chủ đề tự tạo hoặc do AI sinh từ tài liệu. Thuật toán lặp lại ngắt quãng (SRS) ưu tiên những câu hay sai. |
| Nụ cười | ML Kit kiểm tra mắt mở và miệng cười; RIC-MobileFaceNet kiểm tra người thật. Ảnh cười tươi nhất được lưu vào "Bảo tàng nụ cười". |
| Quét mã QR / barcode | Phải đi tới chỗ dán mã đã đăng ký trước rồi quét. |

**Công nghệ:**
- Ngôn ngữ và giao diện: Kotlin 2.0, Jetpack Compose (Material 3).
- Kiến trúc: MVVM, Coroutines + Flow.
- Lưu trữ: Room.
- Camera và nhận diện: CameraX, ML Kit (Face Detection, Barcode Scanning).
- Chạy mô hình: LiteRT (TFLite).
- Mạng: Retrofit + OkHttp.
- Hiển thị công thức toán: KaTeX.

## 9. Cấu trúc repository

```
app/src/main/
├─ assets/fas/h5_th02_s42_fp32.tflite   RIC-MobileFaceNet FP32 (seed 42) dùng trong app
└─ java/com/cong/smartalarm/
   ├─ core/          DI thủ công (AppContainer), Room, mạng, lập lịch báo thức, design system
   ├─ data/          Repository
   ├─ domain/        SrsEngine (lặp lại ngắt quãng)
   ├─ navigation/    NavHost, thanh điều hướng
   └─ feature/
      ├─ smile/      Thử thách nụ cười: FaceMissionAnalyzer (2 luồng), LivenessChecker (TFLite)
      ├─ quiz/       Trắc nghiệm tắt chuông
      ├─ qr/         Quét mã QR / barcode
      ├─ topic/      Chủ đề, sinh câu hỏi bằng AI
      └─ alarmlist/, alarmedit/, ringing/, mission/, museum/, stats/, premium/
app/src/test/        Unit test (SrsMath, giờ báo thức kế tiếp, biểu đồ 7 ngày)
docs/                Báo cáo thiết kế FAS, báo cáo OOAD và phân tích thiết kế, sơ đồ PlantUML / Mermaid
```

## 10. Tái lập kết quả

- **Mô hình trong app:** `assets/fas/h5_th02_s42_fp32.tflite`.
  - Đầu vào: NHWC 1×128×128×3, chuẩn hoá về [-1, 1] bằng `(x/255 − 0,5)/0,5`.
  - Ngưỡng τ = 0,8727 (`LivenessChecker.THRESHOLD`), chọn trên val thường tại BPCER = 5%.
- **Cố định được:**
  - Danh sách ảnh của từng tập (tệp manifest).
  - Seed 42/43/44, dùng cho cả thứ tự dữ liệu lẫn tham số làm tối.
  - Mã MobileFaceNet và MiniFASNetV2 lấy ở một commit cố định.
- **Chưa có trong repo này:** notebook tiền xử lý, huấn luyện, xuất TFLite và script đo trên máy. Các phần này nằm trong đồ án tốt nghiệp và sẽ được đưa lên sau.

## 11. Phần việc của tôi

Theo lịch sử commit của repo:

- **Phần AI (đồ án tốt nghiệp, tôi làm toàn bộ):**
  - Tiền xử lý CelebA-Spoof và chia tập theo người.
  - Thiết kế phép mô phỏng thiếu sáng và quy tắc đánh giá.
  - Huấn luyện, so sánh 3 mô hình nền và 5 hướng can thiệp.
  - Xuất TFLite, thử lượng tử hoá, đo trên điện thoại.
  - Tích hợp quy trình hai luồng vào thử thách nụ cười.
- **Ứng dụng Alarm:** tôi viết phần lớn (53/57 commit): báo thức, trắc nghiệm + SRS, thử thách nụ cười, bảo tàng nụ cười, thống kê, giao diện. Thành viên còn lại làm quét QR / barcode, màn Premium, một phần logic câu hỏi, chế độ sáng/tối và tài liệu.
