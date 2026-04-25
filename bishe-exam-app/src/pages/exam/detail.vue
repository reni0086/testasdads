<template>
    <view class="exam-detail-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载考试信息...</text>
        </view>

        <!-- 加载失败 -->
        <view class="state-view" v-else-if="loadError">
            <text class="state-text">加载失败，请返回重试</text>
            <button class="retry-btn" @click="goBack">返回</button>
        </view>

        <!-- 考试信息 -->
        <view class="exam-info" v-else>
            <view class="exam-title">
                {{ exam.title || '考试详情' }}
            </view>

            <view class="exam-stats">
                <view class="stat-item">
                    <text class="stat-label">考试时间</text>
                    <text class="stat-value">{{ exam.time || 0 }}小时</text>
                </view>
                <view class="stat-item">
                    <text class="stat-label">题目数量</text>
                    <text class="stat-value">{{ exam.eqCount || 0 }}题</text>
                </view>
                <view class="stat-item">
                    <text class="stat-label">总分</text>
                    <text class="stat-value">{{ exam.totalScore || 0 }}分</text>
                </view>
                <view class="stat-item">
                    <text class="stat-label">及格分</text>
                    <text class="stat-value">{{ exam.passScore || 0 }}分</text>
                </view>
            </view>

            <view class="exam-rules">
                <view class="section-title">考试规则</view>
                <view class="rule-item">
                    <text class="iconfont icon-right" style="color: #4facfe;"></text>
                    <text class="rule-text">考试时长为 {{ exam.time || 0 }}小时，时间到自动提交</text>
                </view>
                <view class="rule-item">
                    <text class="iconfont icon-right" style="color: #4facfe;"></text>
                    <text class="rule-text">考试过程中请勿切换应用，否则可能影响成绩</text>
                </view>
                <view class="rule-item">
                    <text class="iconfont icon-right" style="color: #4facfe;"></text>
                    <text class="rule-text">考试结束后将显示成绩和答案解析</text>
                </view>
                <view class="rule-item">
                    <text class="iconfont icon-right" style="color: #4facfe;"></text>
                    <text class="rule-text">考试成绩将记录在个人档案中</text>
                </view>
                <view class="rule-item">
                    <text class="iconfont icon-right" style="color: #f44336;"></text>
                    <text class="rule-text">作弊按0分处理，切屏即为作弊</text>
                </view>
            </view>

            <view class="start-section">
                <button class="start-btn" @click="startExam">
                    开始考试
                </button>
            </view>
        </view>
    </view>
</template>

<script setup>
import {ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'

const exam = ref({})
const loading = ref(true)
const loadError = ref(false)
const BASE_URL = 'http://10.99.161.44:8080'

const goBack = () => {
    uni.navigateBack()
}

onLoad((options) => {
    if (!options.id) {
        uni.showToast({ title: '参数错误', icon: 'none' })
        loading.value = false
        loadError.value = true
        return
    }
    loading.value = true
    loadError.value = false
    const token = uni.getStorageSync('App-Token') || ''
    uni.request({
        url: BASE_URL + '/exam/exam/' + options.id,
        method: 'GET',
        header: { 'Authorization': 'Bearer ' + token },
        timeout: 10000,
        success: (res) => {
            if (res.statusCode === 200 && res.data && res.data.data) {
                exam.value = res.data.data
            } else {
                exam.value = {}
                uni.showToast({ title: '获取考试信息失败', icon: 'none' })
            }
            loading.value = false
        },
        fail: () => {
            exam.value = {}
            loading.value = false
            loadError.value = true
        }
    })
})

const startExam = () => {
    if (!exam.value.examId) {
        uni.showToast({ title: '考试信息不完整', icon: 'none' })
        return
    }
    uni.showModal({
        title: '开始考试',
        content: '考试即将开始，确认后将进入答题页面。请确保已了解考试规则并准备就绪。',
        confirmText: '开始考试',
        cancelText: '再看看',
        success: function (res) {
            if (res.confirm) {
                uni.navigateTo({
                    url: '/pages/exam/questions?id=' + exam.value.examId
                })
            }
        }
    })
}
</script>

<style lang="scss">
page {
    background-color: #f8f9fa;
}

.exam-detail-container {
    padding-top: 20px;
    min-height: 100vh;
}

.state-view {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding-top: 100px;

    .state-text {
        font-size: 14px;
        color: #999;
        margin-bottom: 20px;
    }

    .retry-btn {
        width: 120px;
        height: 36px;
        background: #4facfe;
        color: white;
        border-radius: 18px;
        font-size: 14px;
        border: none;
    }
}

.exam-info {
    padding: 20px;

    .exam-title {
        background: white;
        border-radius: 15px;
        padding: 20px;
        font-size: 20px;
        font-weight: 600;
        color: #333;
        margin-bottom: 15px;
        box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
    }

    .exam-stats {
        background: white;
        border-radius: 15px;
        padding: 20px;
        margin-bottom: 15px;
        box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 15px;

        .stat-item {
            display: flex;
            flex-direction: column;

            .stat-label {
                font-size: 14px;
                color: #999;
                margin-bottom: 5px;
            }

            .stat-value {
                font-size: 18px;
                font-weight: 600;
                color: #333;
            }
        }
    }

    .exam-rules {
        background: white;
        border-radius: 15px;
        padding: 20px;
        margin-bottom: 15px;
        box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);

        .section-title {
            font-size: 18px;
            font-weight: 600;
            color: #333;
            margin-bottom: 15px;
        }

        .rule-item {
            display: flex;
            align-items: flex-start;
            margin-bottom: 12px;

            .iconfont {
                font-size: 16px;
                margin-right: 10px;
                margin-top: 2px;
            }

            .rule-text {
                font-size: 14px;
                color: #666;
                flex: 1;
                line-height: 1.5;
            }
        }
    }

    .start-section {
        padding: 20px 0 30px;
        text-align: center;

        .start-btn {
            background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
            border: none;
            color: white;
            font-size: 15px;
            font-weight: 500;
            border-radius: 8px;
            height: 44px;
            width: 80%;
        }
    }
}
</style>
