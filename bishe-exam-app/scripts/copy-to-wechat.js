const fs = require('fs-extra');
const path = require('path');

const projectRoot = path.join(__dirname, '..');

async function copyToWechatDir() {
    try {
        // Main output directory (contains app.json, pages, etc.)
        const mainOutput = path.join(projectRoot, 'dist');
        // Static files directory (contains static assets)
        const staticOutput = path.join(projectRoot, 'dist/build/mp-weixin/static');
        
        const destDir = path.join(projectRoot, 'unpackage/dist/dev/mp-weixin');
        
        console.log(`主输出目录: ${mainOutput}`);
        console.log(`静态文件目录: ${staticOutput}`);
        console.log(`目标目录: ${destDir}`);
        
        // Copy main output
        await fs.ensureDir(destDir);
        await fs.emptyDir(destDir);
        await fs.copy(mainOutput, destDir);
        console.log('已复制主输出文件');
        
        // Copy static files (overwrite existing)
        if (await fs.pathExists(staticOutput)) {
            const destStatic = path.join(destDir, 'static');
            await fs.ensureDir(destStatic);
            await fs.copy(staticOutput, destStatic, { overwrite: true });
            console.log('已复制静态文件');
        }
        
        // Also copy project.config.json from root
        const srcConfig = path.join(projectRoot, 'project.config.json');
        const destConfig = path.join(destDir, 'project.config.json');
        if (await fs.pathExists(srcConfig)) {
            await fs.copy(srcConfig, destConfig);
            console.log('已复制 project.config.json');
        }
        
        console.log('已成功复制所有编译文件到 unpackage/dist/dev/mp-weixin');
    } catch (err) {
        console.error('复制失败:', err);
    }
}

copyToWechatDir();
