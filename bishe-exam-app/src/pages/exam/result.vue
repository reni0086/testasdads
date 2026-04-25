<template>
    <view class="result-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载成绩...</text>
        </view>

        <!-- 加载失败 -->
        <view class="state-view" v-else-if="loadError">
            <text class="state-text">加载失败</text>
            <button class="retry-btn" @click="backToHome">返回首页</button>
        </view>

        <!-- 成绩展示 -->
        <view class="result-content" v-else>
            <view class="score-section">
                <view class="score-circle" :class="getScoreClass()">
                    <text class="score">{{ examResult.score || 0 }}</text>
                    <text class="score-text">得分</text>
                </view>
                <view class="score-info">
                    <text class="exam-name">{{ examResult.title || '考试' }}</text>
                    <view class="result-status" :class="getScoreClass()">
                        <text style="font-size: 14px; font-weight: 600;">{{ examResult.status || '未知' }}</text>
                    </view>
                </view>
            </view>

            <view class="stats-section">
                <view class="stat-item">
                    <text class="stat-value">{{ examResult.questionCount || 0 }}</text>
                    <text class="stat-label">题目总数</text>
                </view>
                <view class="stat-item">
                    <text class="stat-value">{{ examResult.correctCount || 0 }}</text>
                    <text class="stat-label">答对题数</text>
                </view>
            </view>

            <view class="action-buttons">
                <button class="btn view-btn" @click="viewSummary">查看成绩分析</button>
                <button class="btn view-btn" @click="viewAnswers">查看答案解析</button>
                <button class="btn view-btn" @click="backToHome">返回首页</button>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref } from 'vue';
import { onLoad } from "@dcloudio/uni-app";

const examResult = ref({});
const examId = ref(null);
const euId = ref(null);
const loading = ref(true);
const loadError = ref(false);
const BASE_URL = 'http://10.99.161.44:8080';

const getScoreClass = () => {
    const status = examResult.value.status || '';
    if (status === '考试通过') return 'passed';
    if (status === '已终止') return 'failed';
    if (status === '考试未通过') return 'failed';
    return 'pending';
};

const viewSummary = () => {
    if (examId.value) {
        uni.navigateTo({
            url: '/pages/exam/resultSummary?examId=' + examId.value
        });
    } else {
        uni.showToast({ title: '无法查看', icon: 'none' });
    }
};

const viewAnswers = () => {
    if (examId.value) {
        uni.redirectTo({
            url: '/pages/exam/analysis?examId=' + examId.value
        });
    } else {
        uni.showToast({ title: '无法查看', icon: 'none' });
    }
};

const backToHome = () => {
    uni.switchTab({
        url: '/pages/index'
    });
};

const fetchResult = () => {
    const token = uni.getStorageSync('App-Token') || '';
    uni.request({
        url: BASE_URL + '/exam/eu/' + euId.value,
        method: 'GET',
        header: { 'Authorization': 'Bearer ' + token },
        timeout: 10000,
        success: (res) => {
            console.log('[result] /eu/ response:', JSON.stringify(res.data));
            if (res.statusCode === 200 && res.data && res.data.data) {
                examResult.value = res.data.data;
                console.log('[result] loaded data:', JSON.stringify(examResult.value));
                loading.value = false;
            } else {
                if (res.data && res.data.data && res.data.data.status === '已终止') {
                    examResult.value = res.data.data;
                    loading.value = false;
                } else {
                    loadError.value = true;
                    loading.value = false;
                }
            }
        },
        fail: (err) => {
            console.log('[result] /eu/ request failed:', JSON.stringify(err));
            loadError.value = true;
            loading.value = false;
        }
    });
};

onLoad((options) => {
    console.log('[result] onLoad called, options:', JSON.stringify(options));
    let result = null;

    // 优先从 URL 参数读取（切屏终止时通过参数传递）
    if (options.terminated === '1') {
        examResult.value = {
            score: 0,
            status: '已终止',
            title: '',
            questionCount: 0,
            correctCount: 0
        };
        console.log('[result] terminated=1, showing 0 score');
        loading.value = false;
        return;
    }

    // 正常提交后通过 URL 参数读取
    if (options.examId && options.euId && Number(options.euId) !== 0) {
        examId.value = options.examId;
        euId.value = options.euId;
        fetchResult();
        return;
    }

    try {
        const stored = uni.getStorageSync('examSubmitResult');
        if (stored) {
            result = JSON.parse(stored);
            uni.removeStorageSync('examSubmitResult');
        }
    } catch (e) {
        console.error('[result] parse storage error:', e);
    }

    if (!result && options.result) {
        try {
            result = JSON.parse(decodeURIComponent(options.result));
        } catch (e) {
            console.error('[result] parse url error:', e);
        }
    }

    if (!result) {
        loading.value = false;
        loadError.value = true;
        return;
    }

    examId.value = result.examId || null;
    euId.value = result.euId || null;
    console.log('[result] onLoad, examId:', examId.value, 'euId:', euId.value);

    if (euId.value === null || euId.value === undefined || euId.value === '') {
        loading.value = false;
        loadError.value = true;
        console.log('[result] euId is empty, showing error');
        return;
    }

    // 切屏终止时 euId 为 0 或空字符串，显示零分
    if (Number(euId.value) === 0) {
        examResult.value = {
            score: 0,
            status: '已终止',
            title: '',
            questionCount: 0,
            correctCount: 0
        };
        loading.value = false;
        return;
    }

    fetchResult();
});
</script>

<style lang="scss">
page {
  background-color: #f8f9fa;
}

.result-container {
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

.result-content {
    padding: 20px;

    .score-section {
        background: white;
        border-radius: 15px;
        padding: 30px 20px;
        text-align: center;
        margin-bottom: 20px;
        box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);

        .score-circle {
            width: 120px;
            height: 120px;
            border-radius: 50%;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            margin: 0 auto 20px;

            &.passed {
                background: linear-gradient(135deg, #4caf50 0%, #8bc34a 100%);
                color: white;
            }
            &.failed {
                background: linear-gradient(135deg, #f44336 0%, #ff9800 100%);
                color: white;
            }
            &.pending {
                background: linear-gradient(135deg, #999 0%, #ccc 100%);
                color: white;
            }

            .score {
                font-size: 36px;
                font-weight: 700;
            }
            .score-text {
                font-size: 16px;
            }
        }

        .score-info {
            .exam-name {
                font-size: 18px;
                font-weight: 600;
                color: #333;
                display: block;
                margin-bottom: 10px;
            }

            .result-status {
                display: inline-block;
                padding: 5px 15px;
                border-radius: 20px;
                font-size: 14px;

                &.passed {
                    background: rgba(76, 175, 80, 0.1);
                    color: #4caf50;
                }
                &.failed {
                    background: rgba(244, 67, 54, 0.1);
                    color: #f44336;
                }
                &.pending {
                    background: rgba(0, 0, 0, 0.05);
                    color: #999;
                }
            }
        }
    }

    .stats-section {
        background: white;
        border-radius: 15px;
        padding: 20px;
        margin-bottom: 20px;
        box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
        display: flex;
        justify-content: space-around;
        text-align: center;

        .stat-item {
            .stat-value {
                display: block;
                font-size: 24px;
                font-weight: 700;
                color: #333;
                margin-bottom: 5px;
            }
            .stat-label {
                font-size: 14px;
                color: #999;
            }
        }
    }

    .action-buttons {
        display: flex;
        flex-direction: column;
        gap: 12px;
        padding: 0 20px 20px;

        .btn {
            height: 44px;
            border-radius: 8px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 15px;
            font-weight: 500;
        }

        .view-btn {
            background: white;
            color: #333;
            border: 1px solid #e0e0e0;
        }
    }
}
</style>
