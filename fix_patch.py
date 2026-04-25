import re

# Patch the submit success handler in dist/pages/exam/questions.js
with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\dist\pages\exam\questions.js', 'r', encoding='utf-8') as f:
    content = f.read()

old = 'success:t=>{console.log("[DEBUG] status:",t.statusCode,"code:",t.data&&t.data.code,"data:",JSON.stringify(t.data)),if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code){const u=t.data.data'
new = 'success:t=>{console.log("[DEBUG] status:",t.statusCode,"code:",t.data&&t.data.code,"data:",JSON.stringify(t.data));if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code){const u=t.data.data'

if old in content:
    content = content.replace(old, new, 1)
    print('patched success handler in dist')
else:
    print('dist success pattern not found')

# Patch the behavior report in onBackPress in dist
old2 = 'console.log("[DEBUG] behavior resp:",JSON.stringify(t));const u=t&&t.data?t.data:{}'
new2 = 'console.log("[DEBUG] behavior resp:",JSON.stringify(t));const u=t&&t.data?t.data:{}'

if old2 in content:
    print('dist behavior already patched correctly')
else:
    old2b = 'console.log("[DEBUG] behavior resp:",JSON.stringify(t));const u=t&&t.data?t.data:{}'
    if old2b in content:
        print('dist behavior already correct')
    else:
        print('dist behavior pattern not found, trying alternate')
        old_alt = ',u=t&&t.data?t.data:{}'
        if old_alt in content:
            content = content.replace(old_alt, ';const u=t&&t.data?t.data:{}', 1)
            print('patched dist behavior (alt)')

with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\dist\pages\exam\questions.js', 'w', encoding='utf-8') as f:
    f.write(content)

# Now patch unpackage version
with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\unpackage\dist\dev\mp-weixin\pages\exam\questions.js', 'r', encoding='utf-8') as f:
    content2 = f.read()

old = 'success:t=>{console.log("[DEBUG] status:",t.statusCode,"code:",t.data&&t.data.code,"data:",JSON.stringify(t.data)),if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code){const u=t.data.data'
new = 'success:t=>{console.log("[DEBUG] status:",t.statusCode,"code:",t.data&&t.data.code,"data:",JSON.stringify(t.data));if(e.index.hideLoading(),200===t.statusCode&&t.data&&200===t.data.code){const u=t.data.data'

if old in content2:
    content2 = content2.replace(old, new, 1)
    print('patched success handler in unpackage')
else:
    print('unpackage success pattern not found')

if ';const u=t&&t.data?t.data:{}' in content2:
    print('unpackage behavior already correct')
else:
    if ',u=t&&t.data?t.data:{}' in content2:
        content2 = content2.replace(',u=t&&t.data?t.data:{}', ';const u=t&&t.data?t.data:{}', 1)
        print('patched unpackage behavior')

with open(r'C:\Users\Ren\Desktop\bishe\bishe-exam-app\unpackage\dist\dev\mp-weixin\pages\exam\questions.js', 'w', encoding='utf-8') as f:
    f.write(content2)

print('done')
