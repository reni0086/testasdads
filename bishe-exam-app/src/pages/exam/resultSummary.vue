<template>
    <view class="summary-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载成绩分析...</text>
        </view>

        <!-- 加载失败 -->
        <view class="state-view" v-else-if="loadError">
            <text class="state-text">加载失败</text>
            <button class="retry-btn" @click="goBack">返回</button>
        </view>

        <!-- 分析内容 -->
        <view class="summary-content" v-else>

            <!-- 顶部卡片：成绩总览 -->
            <view class="score-card" :class="passed ? 'score-card-passed' : 'score-card-failed'">
                <view class="score-left">
                    <text class="score-num">{{ report.score || 0 }}</text>
                    <text class="score-denom">/{{ report.totalScore || 100 }}分</text>
                </view>
                <view class="score-right">
                    <text class="pass-label" :class="passed ? 'pass-label-pass' : 'pass-label-fail'">{{ report.status || '未知' }}</text>
                    <text class="pass-threshold">及格线 {{ report.passScore || 60 }}分</text>
                </view>
                <view class="score-ring">
                    <circleProgress :percent="report.totalAccuracy || 0" :color="passed ? '#52c41a' : '#ff4d4f'" />
                </view>
            </view>

            <!-- AI 总结 -->
            <view class="ai-summary-card" v-if="report.summary">
                <view class="ai-header">
                    <text class="ai-icon">✦</text>
                    <text class="ai-title">成绩总结</text>
                </view>
                <text class="ai-text">{{ report.summary }}</text>
            </view>

            <!-- 核心数据 -->
            <view class="core-stats-card">
                <view class="core-stat-item">
                    <text class="core-val">{{ report.totalQuestions || 0 }}</text>
                    <text class="core-label">总题数</text>
                </view>
                <view class="core-stat-item">
                    <text class="core-val core-val-correct">{{ report.totalCorrect || 0 }}</text>
                    <text class="core-label">答对</text>
                </view>
                <view class="core-stat-item">
                    <text class="core-val core-val-wrong">{{ (report.totalQuestions || 0) - (report.totalCorrect || 0) }}</text>
                    <text class="core-label">答错</text>
                </view>
                <view class="core-stat-item">
                    <text class="core-val core-val-accent">{{ report.totalAccuracy || 0 }}%</text>
                    <text class="core-label">正确率</text>
                </view>
            </view>

            <!-- 耗时 -->
            <view class="time-card" v-if="report.durationSeconds">
                <text class="time-icon">⏱</text>
                <text class="time-text">本次考试用时 {{ formatDuration(report.durationSeconds) }}</text>
            </view>

            <!-- 难度分析 -->
            <view class="section-title">◈ 按难度分析</view>
            <view class="diff-card" v-for="item in report.detail" :key="item.difficultyLevel">
                <view class="diff-header">
                    <view class="diff-tag" :class="'diff-tag-' + diffToClass(item.difficultyLevel)">{{ item.difficultyLevel }}</view>
                    <text class="diff-acc">{{ item.accuracy || 0 }}%</text>
                </view>
                <view class="diff-bar-wrap">
                    <view class="diff-bar" :class="'diff-bar-' + diffToClass(item.difficultyLevel)" :style="{ width: (item.accuracy || 0) + '%' }"></view>
                </view>
                <view class="diff-footer">
                    <text>共{{ item.questionCount || 0 }}题 · 答对{{ item.correctCount || 0 }}题 · 失分{{ item.lostScore || 0 }}分</text>
                </view>
            </view>

            <!-- 题型分析 -->
            <view class="section-title">◈ 按题型分析</view>
            <view class="type-list">
                <view class="type-card" v-for="item in report.typeDetail" :key="item.questionType">
                    <view class="type-left">
                        <text class="type-name">{{ item.questionType }}</text>
                        <text class="type-count">共{{ item.questionCount || 0 }}题</text>
                    </view>
                    <view class="type-right">
                        <text class="type-correct">{{ item.correctCount || 0 }}</text>
                        <text class="type-label">/ {{ item.questionCount || 0 }} 正确</text>
                    </view>
                    <view class="type-bar-bg">
                        <view class="type-bar-fill" :style="{ width: (item.accuracy || 0) + '%' }"></view>
                    </view>
                </view>
            </view>

            <!-- 学习建议 -->
            <view class="section-title">◈ 学习建议</view>
            <view class="tips-list">
                <view class="tip-card" v-for="(tip, idx) in report.studyTips" :key="idx">
                    <view class="tip-badge">{{ idx + 1 }}</view>
                    <view class="tip-body">
                        <text class="tip-title">{{ tip.title }}</text>
                        <text class="tip-content">{{ tip.content }}</text>
                    </view>
                </view>
            </view>

            <!-- 底部按钮 -->
            <view class="bottom-btns">
                <button class="btn btn-outline" @click="viewAnalysis">查看答案解析</button>
                <button class="btn btn-primary" @click="goHome">返回首页</button>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { onLoad } from "@dcloudio/uni-app";

const report = ref({});
const loading = ref(true);
const loadError = ref(false);
const currentExamId = ref(null);
const BASE_URL = 'http://10.99.161.44:8080';

const passed = computed(() => report.value.passed === true);

// 将中文难度转为 CSS class 后缀
const diffToClass = (level) => {
    if (level === '简单') return 'simple';
    if (level === '困难') return 'hard';
    return 'medium';
};

const formatDuration = (seconds) => {
    if (!seconds) return '';
    const h = Math.floor(seconds / 3600);
    const m = Math.floor((seconds % 3600) / 60);
    const s = seconds % 60;
    if (h > 0) return `${h}小时${m}分钟`;
    if (m > 0) return `${m}分${s}秒`;
    return `${s}秒`;
};

const apiGet = (path) => new Promise(resolve => {
    const token = uni.getStorageSync('App-Token') || '';
    uni.request({
        url: BASE_URL + path,
        method: 'GET',
        header: { 'Authorization': 'Bearer ' + token },
        timeout: 10000,
        success: (res) => {
            if (res.statusCode === 200 && res.data) resolve(res.data.data || res.data);
            else resolve(null);
        },
        fail: () => resolve(null)
    });
});

const goBack = () => { uni.navigateBack(); };

const viewAnalysis = () => {
    if (currentExamId.value) {
        uni.navigateTo({ url: '/pages/exam/analysis?examId=' + currentExamId.value });
    }
};

const goHome = () => {
    uni.switchTab({ url: '/pages/index' });
};

onLoad((options) => {
    if (!options.examId) {
        loading.value = false;
        loadError.value = true;
        return;
    }
    currentExamId.value = options.examId;
    loading.value = true;
    loadError.value = false;

    apiGet('/exam/er/report/user/' + options.examId).then(data => {
        if (data) {
            report.value = data;
        }
        loading.value = false;
        if (!data) loadError.value = true;
    }).catch(() => {
        loading.value = false;
        loadError.value = true;
    });
});
</script>

<!-- 圆形进度条组件 -->
<script>
export default {
    options: { styleIsolation: 'shared' }
}
</script>

<style>
page { background-color: #f0f2f5; }

.summary-container { min-height: 100vh; }

.state-view { display: flex; flex-direction: column; align-items: center; justify-content: center; padding-top: 100px; }
.state-text { font-size: 14px; color: #999; margin-bottom: 20px; }
.retry-btn { width: 120px; height: 36px; background: #4facfe; color: white; border-radius: 18px; font-size: 14px; border: none; }

.summary-content { padding: 16px; padding-bottom: 40px; }

/* 顶部成绩卡片 */
.score-card { background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%); border-radius: 20px; padding: 24px; color: white; display: flex; align-items: center; margin-bottom: 16px; position: relative; overflow: hidden; }
.score-card-passed { background: linear-gradient(135deg, #52c41a 0%, #73d13d 100%); }
.score-card-failed { background: linear-gradient(135deg, #ff4d4f 0%, #ff7875 100%); }
.score-left { flex: 1; }
.score-num { font-size: 48px; font-weight: 800; line-height: 1; }
.score-denom { font-size: 14px; opacity: 0.8; margin-left: 4px; }
.score-right { flex: 1; text-align: center; }
.pass-label { font-size: 20px; font-weight: 700; display: block; margin-bottom: 4px; }
.pass-label-pass { color: #d9f7be; }
.pass-label-fail { color: #fff1f0; }
.pass-threshold { font-size: 12px; opacity: 0.75; }
.score-ring { width: 70px; height: 70px; flex-shrink: 0; }

/* AI 总结 */
.ai-summary-card { background: white; border-radius: 16px; padding: 18px; margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.ai-header { display: flex; align-items: center; margin-bottom: 10px; }
.ai-icon { font-size: 16px; color: #4facfe; margin-right: 6px; }
.ai-title { font-size: 15px; font-weight: 600; color: #333; }
.ai-text { font-size: 14px; color: #555; line-height: 1.7; }

/* 核心数据 */
.core-stats-card { background: white; border-radius: 16px; padding: 20px; margin-bottom: 16px; display: flex; justify-content: space-around; text-align: center; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.core-stat-item { flex: 1; }
.core-val { display: block; font-size: 26px; font-weight: 700; color: #333; margin-bottom: 4px; }
.core-val-correct { color: #52c41a; }
.core-val-wrong { color: #ff4d4f; }
.core-val-accent { color: #4facfe; }
.core-label { font-size: 12px; color: #999; }

/* 耗时 */
.time-card { background: white; border-radius: 12px; padding: 14px 18px; margin-bottom: 16px; display: flex; align-items: center; box-shadow: 0 2px 8px rgba(0,0,0,0.04); }
.time-icon { font-size: 16px; margin-right: 8px; }
.time-text { font-size: 14px; color: #666; }

/* 分隔标题 */
.section-title { font-size: 16px; font-weight: 600; color: #333; margin: 20px 0 12px 4px; }

/* 难度分析 */
.diff-card { background: white; border-radius: 14px; padding: 16px; margin-bottom: 10px; box-shadow: 0 2px 8px rgba(0,0,0,0.05); }
.diff-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.diff-tag { display: inline-block; padding: 3px 12px; border-radius: 12px; font-size: 13px; font-weight: 500; }
.diff-tag-simple { background: #f6ffed; color: #52c41a; border: 1px solid #b7eb8f; }
.diff-tag-medium { background: #fffbe6; color: #faad14; border: 1px solid #ffe58f; }
.diff-tag-hard { background: #fff2f0; color: #ff4d4f; border: 1px solid #ffccc7; }
.diff-acc { font-size: 20px; font-weight: 700; color: #333; }
.diff-bar-wrap { height: 8px; background: #f0f0f0; border-radius: 4px; overflow: hidden; margin-bottom: 8px; }
.diff-bar { height: 100%; border-radius: 4px; transition: width 0.6s ease; }
.diff-bar-simple { background: linear-gradient(90deg, #52c41a, #73d13d); }
.diff-bar-medium { background: linear-gradient(90deg, #faad14, #ffc53d); }
.diff-bar-hard { background: linear-gradient(90deg, #ff4d4f, #ff7875); }
.diff-footer { font-size: 12px; color: #999; }

/* 题型分析 */
.type-list { margin-bottom: 10px; }
.type-card { background: white; border-radius: 14px; padding: 16px; margin-bottom: 10px; box-shadow: 0 2px 8px rgba(0,0,0,0.05); display: flex; flex-direction: column; gap: 10px; }
.type-left { display: flex; justify-content: space-between; align-items: center; }
.type-name { font-size: 15px; font-weight: 600; color: #333; }
.type-count { font-size: 12px; color: #999; }
.type-right { display: flex; align-items: baseline; gap: 4px; }
.type-correct { font-size: 22px; font-weight: 700; color: #52c41a; }
.type-label { font-size: 12px; color: #999; }
.type-bar-bg { height: 6px; background: #f0f0f0; border-radius: 3px; overflow: hidden; }
.type-bar-fill { height: 100%; background: linear-gradient(90deg, #4facfe, #00f2fe); border-radius: 3px; transition: width 0.6s ease; }

/* 学习建议 */
.tips-list { margin-bottom: 20px; }
.tip-card { background: white; border-radius: 14px; padding: 16px; margin-bottom: 10px; box-shadow: 0 2px 8px rgba(0,0,0,0.05); display: flex; gap: 14px; align-items: flex-start; }
.tip-badge { width: 26px; height: 26px; border-radius: 50%; background: linear-gradient(135deg, #4facfe, #00f2fe); color: white; font-size: 13px; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.tip-body { flex: 1; }
.tip-title { display: block; font-size: 15px; font-weight: 600; color: #333; margin-bottom: 6px; }
.tip-content { font-size: 13px; color: #666; line-height: 1.6; }

/* 底部按钮 */
.bottom-btns { display: flex; gap: 12px; margin-top: 24px; }
.btn { flex: 1; height: 46px; border-radius: 23px; display: flex; align-items: center; justify-content: center; font-size: 15px; font-weight: 500; }
.btn-primary { background: linear-gradient(135deg, #4facfe, #00f2fe); color: white; border: none; }
.btn-outline { background: white; color: #4facfe; border: 1.5px solid #4facfe; }
</style>
