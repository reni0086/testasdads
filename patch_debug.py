import re

with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\dist\pages\exam\questions.js', 'r', encoding='utf-8') as f:
    content = f.read()

# Add debug log before the submit success handler
old = 'success:t=>{if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code)'
new = 'success:t=>{console.log("[DEBUG] status:",t.statusCode,"code:",t.data&&t.data.code,"data:",JSON.stringify(t.data)),if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code)'

if old in content:
    content = content.replace(old, new, 1)
    print('patched success')
else:
    print('pattern not found')

# Also patch the behavior report response parsing in onBackPress
old2 = 'const t=await o("/exam/er/behavior/report",{examId:i.value,eventType:"LEAVE_PAGE"}),u=t&&t.data?t.data:{}'
new2 = 'const t=await o("/exam/er/behavior/report",{examId:i.value,eventType:"LEAVE_PAGE"});console.log("[DEBUG] behavior resp:",JSON.stringify(t));const u=t&&t.data?t.data:{}'

if old2 in content:
    content = content.replace(old2, new2, 1)
    print('patched behavior')
else:
    print('behavior pattern not found')

with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\dist\pages\exam\questions.js', 'w', encoding='utf-8') as f:
    f.write(content)
print('done')
