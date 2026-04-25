import path from 'path';
import fs from 'fs-extra';
import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
import config from "./src/config.js";

// Force WeChat Mini Program platform
process.env.UNI_PLATFORM = 'mp-weixin';

const useSeverSvg = config.useSeverSvg;
let svgTimeout = config.svgTimeout;
const svgDir = path.join(__dirname, 'src/static/icons/svg');

function removeSvg() {
	const svgDistDir = path.join(
		__dirname,
		'unpackage/dist',
		process.env.NODE_ENV === 'production' ? 'build' : 'dev',
		process.env.UNI_PLATFORM === 'app' ? 'app-plus' : process.env.UNI_PLATFORM,
		'static/icons/svg'
	);
	fs.pathExists(svgDistDir).then(exists => {
		if (exists) {
			fs.remove(svgDistDir).then(() => {
				console.info(svgDistDir + "已经移除！");
			}).catch(err => {
				console.error(svgDistDir + "移除失败！");
				console.error(err);
			});
		} else {
			svgTimeout--;
			if (svgTimeout <= 0) {
				console.error("编译时间超时！不再等待删除" + svgDistDir);
				return;
			}
			setTimeout(removeSvg, 1000);
		}
	}).catch(() => {
		console.error(svgDistDir + "状态获取失败！");
	});
}

if (useSeverSvg && process.env.UNI_PLATFORM != 'h5') {
	fs.pathExists(svgDir).then(exists => {
		if (exists) {
			removeSvg();
		}
	});
}

export default defineConfig({
	plugins: [
		uni(),
	],
	resolve: {
		alias: {
			'@': path.resolve(__dirname, 'src'),
		},
	},
	build: {
		rollupOptions: {
			output: {
				manualChunks: {
					vendor: ['vue', '@dcloudio/uni-app'],
				},
			},
		},
		chunkSizeWarningLimit: 1000,
		minify: 'terser',
		terserOptions: {
			compress: {
				drop_console: true,
				drop_debugger: true,
			},
		},
	},
});
