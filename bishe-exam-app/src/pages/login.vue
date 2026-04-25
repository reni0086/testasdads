<template>
	<view class="login-container">
		<view class="login-header">
			<image class="logo" :src="globalConfig.appInfo.logo" mode="aspectFit"></image>
			<view class="title">登录</view>
			<view class="subtitle">欢迎使用</view>
		</view>

		<view class="login-form">
			<view class="form-item">
				<view class="input-wrapper">
					<view class="iconfont icon-user input-icon"></view>
					<input
						v-model="loginForm.username"
						class="input"
						type="text"
						placeholder="请输入账号"
						maxlength="30"
					/>
				</view>
			</view>

			<view class="form-item">
				<view class="input-wrapper">
					<view class="iconfont icon-password input-icon"></view>
					<input
						v-model="loginForm.password"
						type="password"
						class="input"
						placeholder="请输入密码"
						maxlength="20"
					/>
				</view>
			</view>

			<view class="form-item" v-if="captchaEnabled">
				<view class="captcha-wrapper">
					<view class="input-wrapper captcha-input">
						<view class="iconfont icon-code input-icon"></view>
						<input
							v-model="loginForm.code"
							type="number"
							class="input"
							placeholder="请输入验证码"
							maxlength="4"
						/>
					</view>
					<view class="captcha-code" @click="getCode">
						<image :src="captchaImg" class="captcha-img" mode="aspectFit"></image>
					</view>
				</view>
			</view>

			<view class="form-item">
				<button @click="handleLogin" class="login-btn">登录</button>
			</view>
		</view>

		<view class="login-footer">
			<view class="register-link" v-if="register">
				<text class="text">没有账号？</text>
				<text @click="handleUserRegister" class="link">立即注册</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import {
		ref,
		getCurrentInstance,
	} from 'vue'
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		getCodeImg, getInfo
	} from '@/api/login'
	import {
		getToken
	} from '@/utils/auth';
	import config from '@/config'

	import useUserStore from '@/store/modules/user'

	const userStore = useUserStore();

	const {
		proxy
	} = getCurrentInstance();

	const captchaImg = ref('');
	const captchaEnabled = ref(true);
	const register = ref(true);
	const globalConfig = config;
	const loginForm = ref({
		username: "admin",
		password: "admin123",
		code: "",
		uuid: ''
	});

	onLoad(() => {
		if (getToken() != '') {
			getInfo().then(res => {
				uni.reLaunch({url:'/pages/index'})
			}).catch(() => {
				userStore.logOut()
			})
		}
		// 即使后端不可达也不影响页面加载，验证码取不到就算了
		getCode()
	})

	// 用户注册
	const handleUserRegister = () => {
		proxy.$tab.redirectTo(`/pages/register`)
	}
	// 获取图形验证码
	const getCode = () => {
		const baseUrl = config.baseUrl
		uni.request({
			url: baseUrl + '/captchaImage',
			method: 'GET',
			header: { isToken: false },
			dataType: 'json',
			timeout: 20000,
			success: res => {
				if (res.statusCode !== 200 || !res.data || res.data.img === undefined) {
					captchaEnabled.value = false
					return
				}
				loginForm.value.uuid = res.data.uuid || ''
				captchaEnabled.value = res.data.captchaEnabled === undefined ? true : res.data.captchaEnabled
				if (!captchaEnabled.value) return
				// 把 JSON 里的 base64 字符串直接拼成 data URL（后端返回的就是 base64 内容）
				captchaImg.value = 'data:image/jpeg;base64,' + res.data.img
			},
			fail: () => {
				captchaEnabled.value = false
			}
		})
	}
	// 登录方法
	const handleLogin = async () => {
		if (loginForm.value.username === "") {
			proxy.$modal.msgError("请输入您的账号")
		} else if (loginForm.value.password === "") {
			proxy.$modal.msgError("请输入您的密码")
		} else if (loginForm.value.code === "" && captchaEnabled.value) {
			proxy.$modal.msgError("请输入验证码")
		} else {
			proxy.$modal.loading("登录中，请耐心等待...")
			pwdLogin()
		}
	}
	// 密码登录
	const pwdLogin = () => {
		userStore.login(loginForm.value)
			.then(() => {
				loginSuccess()
			})
			.catch(() => {
				// 登录失败，错误已在 userStore.login 中处理
			})
			.finally(() => {
				proxy.$modal.closeLoading()
				if (captchaEnabled.value) {
					getCode()
				}
			})
	}
	// 登录成功后，处理函数
	const loginSuccess = () => {
		userStore.getInfo().then(() => {
			uni.reLaunch({url:'/pages/index'})
		}).catch(() => {
			// token 有效但获取用户信息失败，静默处理
		})
	}
</script>

<style lang="scss">
	page {
		background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
	}

	.login-container {
		padding: 0 30rpx;

		.login-header {
			text-align: center;
			padding: 120rpx 0 80rpx;

			.logo {
				width: 160rpx;
				height: 160rpx;
				border-radius: 20rpx;
				margin: 0 auto 30rpx;
				background: white;
				padding: 20rpx;
				box-shadow: 0 8rpx 20rpx rgba(0, 0, 0, 0.1);
			}

			.title {
				font-size: 40rpx;
				font-weight: 600;
				color: white;
				margin-bottom: 15rpx;
			}

			.subtitle {
				font-size: 28rpx;
				color: rgba(255, 255, 255, 0.9);
			}
		}

		.login-form {
			background: white;
			border-radius: 20rpx;
			padding: 40rpx;
			box-shadow: 0 8rpx 40rpx rgba(0, 0, 0, 0.15);

			.form-item {
				margin-bottom: 30rpx;

				.input-wrapper {
					display: flex;
					align-items: center;
					background: #f8f9fa;
					border-radius: 15rpx;
					padding: 20rpx 25rpx;

					.input-icon {
						font-size: 36rpx;
						color: #6c757d;
						margin-right: 15rpx;
					}

					.input {
						flex: 1;
						font-size: 28rpx;
						color: #333;
						background: transparent;
					}
				}

				.captcha-wrapper {
					display: flex;
					align-items: center;
					gap: 20rpx;

					.captcha-input {
						flex: 1;
					}

					.captcha-code {
						width: 220rpx;
						height: 70rpx;
						border-radius: 15rpx;
						overflow: hidden;
						background: #f8f9fa;

						.captcha-img {
							width: 100%;
							height: 100%;
						}
					}
				}

				.login-btn {
					width: 100%;
					height: 80rpx;
					background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
					border-radius: 15rpx;
					color: white;
					font-size: 32rpx;
					font-weight: 500;
					border: none;
					box-shadow: 0 8rpx 20rpx rgba(102, 126, 234, 0.3);
				}
			}
		}

		.login-footer {
			text-align: center;
			padding: 40rpx 0;

			.agreement,
			.register-link {
				margin-bottom: 20rpx;

				.text {
					font-size: 26rpx;
					color: rgba(255, 255, 255, 0.8);
				}

				.link {
					font-size: 26rpx;
					color: white;
					margin: 0 10rpx;
					text-decoration: underline;
				}
			}
		}
	}
</style>
