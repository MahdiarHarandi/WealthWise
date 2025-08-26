# نام repository روی GitHub
$RepoName = "WealthWise"
# نام کاربری GitHub خودت
$Username = "MahdiarHarandi"
# پیام commit
$CommitMessage = "Initial commit"

# مسیر پروژه (در صورت نیاز تغییر دهید)
$ProjectDir = Get-Location

Write-Host "📁 Moving to project directory: $ProjectDir"

# 1️⃣ مقداردهی اولیه گیت
git init

# 2️⃣ افزودن همه فایل‌ها
git add .

# 3️⃣ ثبت commit
git commit -m "$CommitMessage"

# 4️⃣ اتصال به repository
git remote add origin https://github.com/$Username/$RepoName.git

# 5️⃣ تنظیم شاخه اصلی و push
git branch -M main
git push -u origin main

Write-Host "✅ Project uploaded to https://github.com/$Username/$RepoName"
