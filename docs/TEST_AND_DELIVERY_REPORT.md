# تقرير الاختبارات وبناء مثبت Windows — DR. MAYSAM

## 1. ملخص البنية البرمجية المسلمة
تم بناء مشروع Kotlin + Compose Multiplatform Desktop متكامل ومقسّم إلى 13 وحدة مستقلة:
- `core`, `security`, `database`, `patients`, `appointments`, `medicalrecords`, `dentalchart`, `billing`, `reports`, `backup`, `printing`, `export`, `desktopui`.
- قاعدة بيانات SQLite محلية عبر SQLDelight 2.0.2 تضم جميع الجداول السبعة عشر المطلوبة مع معاملات ذرية (`db.transaction`) ومفاتيح خارجية (`PRAGMA foreign_keys = ON`) ووضع `WAL`.
- ملف سير عمل GitHub Actions الجاهز في `.github/workflows/build-windows.yml` لبناء المشروع واختباره وإنتاج `DR_MAYSAM.msi` و `DR_MAYSAM_Setup.exe` على خادم `windows-latest` متضمناً Java Runtime.

---

## 2. تغطية الاختبارات الآلية المكتوبة في المشروع

| المجموعة | الاختبار | السيناريوهات المغطاة |
| :--- | :--- | :--- |
| `security` | `SecurityTest` | تجزئة PIN بـ PBKDF2-HMAC-SHA256 مع ملح عشوائي، تشفير AES-256-GCM وفك التشفير، صلاحيات الطبيبة ADMIN مقابل السكرتيرة SECRETARY. |
| `reports` (شامل) | `ClinicAcceptanceSuiteTest` | إضافة مريض وإغلاق وإعادة فتح SQLite للتأكد من الحفظ الدائم، حجز عدة مواعيد في اليوم نفسه، اكتشاف تعارض الأوقات (`ConflictError`)، تسجيل زيارتين دون استبدال القديمة، علاج عدة أسنان على مخطط FDI مع إرفاق أشعة، إصدار فاتورة بسعر مخصص للمريض دون تغيير تسعيرة الخدمة الأساسية، دفعة أولى جزئية + دفعة ثانية + حساب الديون، الصندوق والمصاريف، تقارير الإيرادات وحجبها عن السكرتيرة، تصدير PDF و Excel (.xlsx) و CSV والطباعة، وإنشاء نسخة احتياطية مشفرة وفحص سلامتها واستعادتها بعد مسح قاعدة البيانات. |
| `desktopui` | `DesktopUiTest` | اختبار واجهة Compose Desktop عبر `createComposeRule()` للتحقق من شاشة تهيئة PIN الأولى وظهور هوية DR. MAYSAM باللغة العربية. |

---

## 3. حالة التنفيذ في بيئة AI Studio الحالية مقابل Windows Runner
- **ما تم تنفيذه وتسليمه بالكامل**: كافة ملفات الكود البرمجي (Kotlin + Compose Desktop + SQLDelight)، والاختبارات الآلية، وتصميم الأيقونة والشعار، وملفات Gradle وGitHub Actions، والأدلة العربية.
- **ملاحظة بيئة التشغيل**: حاوية التطوير الحالية تعمل على نظام Linux Node.js ولا تتوفر فيها حزمة JDK أو Gradle أو نظام Windows، لذلك **لم يتم تشغيل `gradle test` أو `gradle packageMsi` داخل هذه الحاوية**، وبالتالي لم يتم إنتاج ملف `DR_MAYSAM.msi` الثنائي هنا بعد.
- **خطوة التشغيل لإنتاج ملف التثبيت النهائي**:
  1. ادفع المستودع إلى GitHub لتشغيل Workflow **`Build DR. MAYSAM Windows Installer`** تلقائياً على `windows-latest`، وسيتم تنفيذ `gradle test` ثم `gradle :desktopui:packageMsi :desktopui:packageExe` ورفع `DR_MAYSAM.msi` و `DR_MAYSAM_Setup.exe` في **Artifacts**.
  2. أو على جهاز Windows 10/11 مثبت عليه JDK 17 و Gradle 8.10.2، نفّذ:
     ```powershell
     gradle test
     gradle :desktopui:packageMsi
     ```
     ليتم توليد المثبت داخل `desktopui/build/compose/binaries/main/msi/`.
