@echo off
echo 清理不需要的文件...

REM 删除重复的Excel文件
if exist "AI4UITest功能清单.xlsx" (
    del "AI4UITest功能清单.xlsx"
    echo 已删除: AI4UITest功能清单.xlsx
)

REM 删除模板文件
if exist "moban.docx" (
    del "moban.docx"
    echo 已删除: moban.docx
)

if exist "~$AI4UITest功能清单.xlsx" (
    del "~$AI4UITest功能清单.xlsx"
    echo 已删除: ~$AI4UITest功能清单.xlsx
)

echo 清理完成！