import React, { useState } from 'react';
import {
  CheckCircle2,
  Database,
  Download,
  FileCode2,
  FolderTree,
  HardDrive,
  Languages,
  Layers,
  Lock,
  Monitor,
  ShieldCheck,
  Terminal,
} from 'lucide-react';

type TabKey = 'build' | 'identity' | 'guides';

const MODULES = [
  { name: 'core', descAr: 'النماذج، التعدادات، إدارة الأخطاء المركزية، التنسيق والعملات (SYP/USD)', descEn: 'Models, enums, centralized errors, currency & formatting' },
  { name: 'security', descAr: 'تجزئة كلمات المرور والـ PIN بملح عشوائي PBKDF2، تشفير AES-256-GCM، وصلاحيات الموظفين RBAC', descEn: 'PBKDF2 secret/PIN hashing, AES-256-GCM encryption & granular staff RBAC' },
  { name: 'database', descAr: 'مخطط SQLDelight (17 جدول SQLite محلي)، المعاملات، وسجل التدقيق', descEn: 'SQLDelight schema (17 SQLite tables), transactions & audit log' },
  { name: 'patients', descAr: 'ملفات المرضى، الترقيم التلقائي DM-0001، التاريخ الطبي، المرفقات والأرشفة', descEn: 'Patient EMR, auto file numbers, medical history, attachments & archive' },
  { name: 'appointments', descAr: 'التقويم اليومي والأسبوعي والشهري، كشف التعارض، والحالات السبع والتنبيهات', descEn: 'Daily/weekly/monthly calendar, conflict detection & local reminders' },
  { name: 'medicalrecords', descAr: 'سجل الزيارات التراكمي غير القابل للاستبدال وربطه بالمواعيد', descEn: 'Non-overwriting cumulative visit records linked to appointments' },
  { name: 'dentalchart', descAr: 'مخطط الأسنان التشريحي الدقيق FDI (القواطع/الأنياب/الضواحك/الأرحاء بجذورها) والعلاجات والأشعة', descEn: 'Clinically anatomical FDI permanent & deciduous chart with roots and per-tooth history' },
  { name: 'billing', descAr: 'الخدمات، الفواتير التاريخية، الدفعات الجزئية، الصندوق، والمصاريف', descEn: 'Services, historical invoices, partial payments, cash register & expenses' },
  { name: 'reports', descAr: 'مؤشرات لوحة التحكم والتقارير المالية والسريرية من SQLite', descEn: 'Dashboard KPIs and financial/clinical analytics from SQLite' },
  { name: 'backup', descAr: 'النسخ الاحتياطي المشفر محلياً وإلى USB وفحص السلامة قبل الاستعادة', descEn: 'Encrypted local/USB backups with SHA-256 & integrity verification' },
  { name: 'printing', descAr: 'الطباعة المباشرة عبر طابعات Windows (فواتير، إيصالات، كشوفات)', descEn: 'Native Windows PrinterJob rendering for invoices & statements' },
  { name: 'export', descAr: 'تصدير PDF العربي (ICU4J + OpenPDF) وExcel (.xlsx) وCSV', descEn: 'Arabic PDF, Excel (.xlsx) & UTF-8 BOM CSV export' },
  { name: 'desktopui', descAr: 'شاشة بداية سينمائية بصوت مدمج، شعار DM ثلاثي الأبعاد، إدارة الموظفين وتغليف MSI/EXE', descEn: 'Cinematic splash with embedded audio, 3D DM emblem, staff auth & MSI/EXE packaging' },
];

const TABLES = [
  'Patients', 'MedicalHistory', 'Appointments', 'Visits', 'DentalChart', 'Treatments',
  'Services', 'Invoices', 'InvoiceItems', 'Payments', 'Expenses', 'CashTransactions',
  'Users', 'Notifications', 'AuditLogs', 'Attachments', 'Settings',
];

const PALETTE = [
  { name: 'Pearl White', hex: '#FAF8F5', bgClass: 'bg-[#FAF8F5]', roleAr: 'الخلفية الرئيسية', roleEn: 'Primary Background' },
  { name: 'Ivory', hex: '#F4EFE6', bgClass: 'bg-[#F4EFE6]', roleAr: 'الألواح والقائمة الجانبية', roleEn: 'Sidebar & Surfaces' },
  { name: 'Champagne Gold', hex: '#C5A059', bgClass: 'bg-[#C5A059]', roleAr: 'الهوية والأزرار الرئيسية', roleEn: 'Brand & Primary Actions' },
  { name: 'Warm Beige', hex: '#E6DCCF', bgClass: 'bg-[#E6DCCF]', roleAr: 'الحدود والتفاصيل الدافئة', roleEn: 'Warm Borders & Accents' },
  { name: 'Soft Blush', hex: '#EED6D3', bgClass: 'bg-[#EED6D3]', roleAr: 'التنبيهات واللمسات الطبية', roleEn: 'Soft Medical Highlights' },
];

export default function App() {
  const [lang, setLang] = useState<'ar' | 'en'>('ar');
  const [tab, setTab] = useState<TabKey>('build');
  const isAr = lang === 'ar';

  return (
    <div
      dir={isAr ? 'rtl' : 'ltr'}
      className="min-h-screen bg-[#FAF8F5] text-[#23201D] font-sans antialiased"
    >
      {/* Top Bar */}
      <header className="border-b border-[#DDD2C3] bg-white/90 backdrop-blur sticky top-0 z-10">
        <div className="max-w-6xl mx-auto px-6 py-4 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-xl bg-[#F4EFE6] border border-[#C5A059] flex items-center justify-center shadow-sm">
              <svg viewBox="0 0 64 64" className="w-8 h-8">
                <path
                  d="M32 14 C23 8, 14 14, 17 31 L22 50 C24 53, 28 50, 32 39 C36 50, 40 53, 42 50 L47 31 C50 14, 41 8, 32 14 Z"
                  fill="#C5A059"
                />
                <text
                  x="32"
                  y="33"
                  textAnchor="middle"
                  fill="#FAF8F5"
                  fontSize="13"
                  fontWeight="bold"
                  fontFamily="serif"
                >
                  DM
                </text>
              </svg>
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-wide text-[#23201D]">DR. MAYSAM</h1>
              <p className="text-xs text-[#9A7738]">
                {isAr ? 'د. ميسم ماهر حج حمدو — تطبيق سطح مكتب Windows أصلي' : 'Dr. Maysam Maher Haj Hamdo — Native Windows Desktop App'}
              </p>
            </div>
          </div>

          <button
            onClick={() => setLang(isAr ? 'en' : 'ar')}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg border border-[#C5A059] bg-[#F4EFE6] hover:bg-[#EFE6D6] text-sm font-medium transition cursor-pointer"
          >
            <Languages className="w-4 h-4 text-[#9A7738]" />
            <span>{isAr ? 'English (LTR)' : 'العربية (RTL)'}</span>
          </button>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-6 py-8 space-y-6">
        {/* Explanation Banner */}
        <section className="rounded-2xl border border-[#C5A059]/60 bg-[#F4EFE6] p-6 shadow-sm">
          <div className="flex flex-col md:flex-row md:items-start gap-4">
            <div className="p-3 rounded-xl bg-white border border-[#DDD2C3] shrink-0 w-fit">
              <Monitor className="w-7 h-7 text-[#9A7738]" />
            </div>
            <div className="space-y-2">
              <h2 className="text-lg font-bold text-[#23201D]">
                {isAr
                  ? 'لماذا لا يظهر البرنامج التفاعلي داخل نافذة المعاينة هنا؟'
                  : 'Why doesn’t the live app UI run inside this browser preview?'}
              </h2>
              <p className="text-sm leading-relaxed text-[#4E4740]">
                {isAr
                  ? 'بناءً على طلبك الصريح بعدم إنشاء تطبيق ويب (لا Web App ولا WebView)، تم بناء المشروع بالكامل كتطبيق سطح مكتب أصلي لنظام Windows بلغة Kotlin + Compose Multiplatform Desktop + SQLite. متصفح المعاينة هنا يعرض صفحات الويب فقط ولا يمكنه تشغيل نوافذ Windows الأصلية أو مترجم Kotlin/JDK، لذا تعرض هذه الصفحة لوحة التسليم الكاملة وتعليمات توليد ملف التثبيت DR_MAYSAM.msi.'
                  : 'Per your strict requirement for a native Windows Desktop application (no Web App or WebView), the project is built with Kotlin + Compose Multiplatform Desktop + local SQLite. This browser preview pane only renders web pages and cannot execute native Windows binaries or Kotlin Desktop windows, so this hub documents your completed codebase and Windows MSI build steps.'}
              </p>
            </div>
          </div>
        </section>

        {/* Tabs */}
        <div className="flex flex-wrap gap-2 border-b border-[#DDD2C3] pb-3">
          {[
            { id: 'build' as TabKey, label: isAr ? 'المشروع وبناء MSI لنظام Windows' : 'Project & Windows MSI Build', icon: Terminal },
            { id: 'identity' as TabKey, label: isAr ? 'الهوية البصرية وجداول SQLite' : 'Visual Identity & SQLite Schema', icon: Layers },
            { id: 'guides' as TabKey, label: isAr ? 'دليل الاستخدام والنسخ والاختبارات' : 'Arabic Guides & Test Summary', icon: ShieldCheck },
          ].map((item) => {
            const Icon = item.icon;
            const active = tab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setTab(item.id)}
                className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold transition cursor-pointer ${
                  active
                    ? 'bg-[#C5A059] text-white shadow-sm'
                    : 'bg-white border border-[#DDD2C3] text-[#23201D] hover:bg-[#F4EFE6]'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>

        {tab === 'build' && (
          <div className="space-y-6">
            {/* Windows Installer Steps */}
            <section className="rounded-2xl border border-[#DDD2C3] bg-white p-6 space-y-4">
              <div className="flex items-center gap-2">
                <Download className="w-5 h-5 text-[#9A7738]" />
                <h3 className="text-base font-bold">
                  {isAr ? 'خطوات استخراج ملف التثبيت DR_MAYSAM.msi و DR_MAYSAM_Setup.exe' : 'How to Build DR_MAYSAM.msi & DR_MAYSAM_Setup.exe'}
                </h3>
              </div>
              <div className="grid md:grid-cols-2 gap-4">
                <div className="rounded-xl bg-[#FAF8F5] border border-[#DDD2C3] p-4 space-y-2">
                  <div className="font-semibold text-sm text-[#9A7738]">
                    {isAr ? '1. عبر GitHub Actions (تلقائياً على خادم Windows)' : '1. Via GitHub Actions (Automated Windows Runner)'}
                  </div>
                  <p className="text-xs text-[#5E564E] leading-relaxed">
                    {isAr
                      ? 'قم برفع ملفات المشروع إلى مستودع GitHub. سيعمل الملف .github/workflows/build-windows.yml تلقائياً على windows-latest لتشغيل كافة الاختبارات وتغليف المثبت متضمناً Java Runtime.'
                      : 'Push this repository to GitHub. The workflow .github/workflows/build-windows.yml automatically runs all tests on windows-latest and uploads DR_MAYSAM.msi and DR_MAYSAM_Setup.exe as artifacts.'}
                  </p>
                  <pre className="text-xs bg-[#23201D] text-[#FAF8F5] rounded-lg p-3 overflow-x-auto" dir="ltr">
{`.github/workflows/build-windows.yml
-> Artifact: DR_MAYSAM-Windows-Installer
   ├── DR_MAYSAM.msi
   └── DR_MAYSAM_Setup.exe`}
                  </pre>
                </div>

                <div className="rounded-xl bg-[#FAF8F5] border border-[#DDD2C3] p-4 space-y-2">
                  <div className="font-semibold text-sm text-[#9A7738]">
                    {isAr ? '2. محلياً على جهاز Windows 10 / 11' : '2. Locally on Windows 10 / 11'}
                  </div>
                  <p className="text-xs text-[#5E564E] leading-relaxed">
                    {isAr
                      ? 'على أي جهاز Windows مثبت عليه JDK 17 وGradle 8.10.2، افتح Terminal داخل مجلد المشروع ونفّذ الأوامر التالية:'
                      : 'On any Windows 10/11 machine with JDK 17 and Gradle 8.10.2 installed, run:'}
                  </p>
                  <pre className="text-xs bg-[#23201D] text-[#FAF8F5] rounded-lg p-3 overflow-x-auto" dir="ltr">
{`gradle test
gradle :desktopui:packageMsi :desktopui:packageExe`}
                  </pre>
                </div>
              </div>
            </section>

            {/* 13 Modules Grid */}
            <section className="rounded-2xl border border-[#DDD2C3] bg-white p-6 space-y-4">
              <div className="flex items-center gap-2">
                <FolderTree className="w-5 h-5 text-[#9A7738]" />
                <h3 className="text-base font-bold">
                  {isAr ? 'الوحدات البرمجية الـ 13 المنجزة في المستودع' : '13 Completed Kotlin Gradle Modules'}
                </h3>
              </div>
              <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
                {MODULES.map((m) => (
                  <div key={m.name} className="rounded-xl border border-[#DDD2C3] bg-[#FAF8F5] p-3.5 space-y-1">
                    <div className="flex items-center justify-between">
                      <span className="font-mono text-xs font-bold text-[#9A7738]">:{m.name}</span>
                      <CheckCircle2 className="w-4 h-4 text-[#3E7B67]" />
                    </div>
                    <p className="text-xs text-[#4E4740] leading-relaxed">{isAr ? m.descAr : m.descEn}</p>
                  </div>
                ))}
              </div>
            </section>
          </div>
        )}

        {tab === 'identity' && (
          <div className="space-y-6">
            {/* Color Palette */}
            <section className="rounded-2xl border border-[#DDD2C3] bg-white p-6 space-y-4">
              <h3 className="text-base font-bold">
                {isAr ? 'الهوية البصرية الطبية الفاخرة (Compose Desktop Theme)' : 'Luxury Clinical Visual Identity'}
              </h3>
              <div className="grid sm:grid-cols-5 gap-3">
                {PALETTE.map((c) => (
                  <div key={c.name} className="rounded-xl border border-[#DDD2C3] overflow-hidden bg-[#FAF8F5]">
                    <div className={`h-16 border-b border-[#DDD2C3] ${c.bgClass}`} />
                    <div className="p-3 space-y-0.5">
                      <div className="text-xs font-bold">{c.name}</div>
                      <div className="text-[11px] font-mono text-[#6E655D]">{c.hex}</div>
                      <div className="text-[11px] text-[#9A7738]">{isAr ? c.roleAr : c.roleEn}</div>
                    </div>
                  </div>
                ))}
              </div>
            </section>

            {/* 17 SQLite Tables */}
            <section className="rounded-2xl border border-[#DDD2C3] bg-white p-6 space-y-4">
              <div className="flex items-center gap-2">
                <Database className="w-5 h-5 text-[#9A7738]" />
                <h3 className="text-base font-bold">
                  {isAr ? 'جداول قاعدة بيانات SQLite المحلية (17 جدولاً عبر SQLDelight)' : '17 Local SQLite Tables (SQLDelight)'}
                </h3>
              </div>
              <div className="flex flex-wrap gap-2" dir="ltr">
                {TABLES.map((t) => (
                  <span
                    key={t}
                    className="px-3 py-1.5 rounded-lg bg-[#F4EFE6] border border-[#DDD2C3] font-mono text-xs font-semibold text-[#23201D]"
                  >
                    {t}
                  </span>
                ))}
              </div>
            </section>
          </div>
        )}

        {tab === 'guides' && (
          <div className="grid md:grid-cols-3 gap-4">
            <div className="rounded-2xl border border-[#DDD2C3] bg-white p-5 space-y-3">
              <div className="flex items-center gap-2 text-[#9A7738] font-bold text-sm">
                <FileCode2 className="w-4 h-4" />
                <span>{isAr ? 'دليل الاستخدام العربي' : 'Arabic User Guide'}</span>
              </div>
              <p className="text-xs text-[#4E4740] leading-relaxed">
                {isAr
                  ? 'متوفر في docs/ARABIC_USER_GUIDE.md ويشرح التثبيت على Windows، إعداد رموز PIN لأول مرة، البحث السريع، إدارة المرضى والزيارات التراكمية، مخطط FDI، الفواتير والدفعات الجزئية، والصندوق.'
                  : 'Available in docs/ARABIC_USER_GUIDE.md covering installation, first-run PIN setup, EMR, FDI chart, dual-currency billing, and reporting.'}
              </p>
            </div>

            <div className="rounded-2xl border border-[#DDD2C3] bg-white p-5 space-y-3">
              <div className="flex items-center gap-2 text-[#9A7738] font-bold text-sm">
                <HardDrive className="w-4 h-4" />
                <span>{isAr ? 'دليل النسخ الاحتياطي و USB' : 'Backup & USB Restore Guide'}</span>
              </div>
              <p className="text-xs text-[#4E4740] leading-relaxed">
                {isAr
                  ? 'متوفر في docs/BACKUP_AND_RESTORE_GUIDE.md ويوضح إنشاء نسخ .drmbkp مشفرة بـ AES-256 شاملة الصور والأشعة، وفحص البصمة SHA-256 وPRAGMA integrity_check قبل الاستعادة.'
                  : 'Available in docs/BACKUP_AND_RESTORE_GUIDE.md detailing AES-256 encrypted .drmbkp archives, USB detection, and pre-restore integrity checks.'}
              </p>
            </div>

            <div className="rounded-2xl border border-[#DDD2C3] bg-white p-5 space-y-3">
              <div className="flex items-center gap-2 text-[#9A7738] font-bold text-sm">
                <Lock className="w-4 h-4" />
                <span>{isAr ? 'تقرير الاختبارات والقبول' : 'Acceptance Test Report'}</span>
              </div>
              <p className="text-xs text-[#4E4740] leading-relaxed">
                {isAr
                  ? 'متوفر في docs/TEST_AND_DELIVERY_REPORT.md ويغطي اختبارات SecurityTest وClinicAcceptanceSuiteTest وDesktopUiTest لجميع سيناريوهات القبول الـ 18.'
                  : 'Available in docs/TEST_AND_DELIVERY_REPORT.md covering SecurityTest, ClinicAcceptanceSuiteTest, and DesktopUiTest.'}
              </p>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
