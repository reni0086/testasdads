<template>
    <view class="page">
        <view class="state-box" v-if="loading">
            <text class="state-text">正在加载考试列表...</text>
        </view>
        <view class="state-box" v-else-if="error">
            <text class="state-text">{{ error }}</text>
            <button class="btn-retry" @click="loadData">重试</button>
        </view>
        <view class="state-box" v-else-if="list.length === 0">
            <text class="state-text">暂无可参加的考试</text>
        </view>
        <view class="content-box" v-else>
            <view class="item" v-for="(item, idx) in list" :key="idx" @click="enterExam(item)">
                <view class="item-top">
                    <text class="item-title">{{ item.title || '未命名考试' }}</text>
                    <view class="item-tag" :style="{ backgroundColor: getColor(item.status) }">
                        <text class="item-tag-text">{{ item.status || '进行中' }}</text>
                    </view>
                </view>
                <view class="item-row">
                    <text class="item-info">考试时长: {{ item.time || 0 }}小时</text>
                </view>
                <view class="item-row item-row-border">
                    <text class="item-info">及格分: {{ item.passScore || 0 }}</text>
                    <text class="item-info">总分: {{ item.totalScore || 0 }}</text>
                </view>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'

const loading = ref(true)
const error = ref('')
const list = ref([])

const getColor = (status) => {
    if (status === '进行中') return '#e3aa23'
    if (status === '考试通过') return '#25982f'
    if (status === '考试未通过') return '#b20e45'
    return '#999'
}

const loadData = () => {
    loading.value = true
    error.value = ''
    uni.request({
        url: 'http://10.99.161.44:8080/exam/eu/selectMyExam',
        method: 'GET',
        header: {
            'Authorization': 'Bearer ' + (uni.getStorageSync('App-Token') || '')
        },
        timeout: 10000,
        success: (res) => {
            if (res.statusCode === 200 && res.data) {
                list.value = Array.isArray(res.data.data) ? res.data.data : []
            } else {
                list.value = []
            }
            loading.value = false
        },
        fail: (err) => {
            console.error('[exam/index] request failed:', err)
            loading.value = false
            error.value = '获取考试列表失败，请检查网络'
        }
    })
}

const enterExam = (item) => {
    const status = item.status || '进行中'
    if (status === '考试通过' || status === '考试未通过') {
        uni.showToast({ title: '您已完成此考试，不可重复作答', icon: 'none' })
        return
    }
    const id = item.examId
    if (!id) {
        uni.showToast({ title: '考试信息不完整', icon: 'none' })
        return
    }
    uni.navigateTo({ url: '/pages/exam/detail?id=' + id })
}

onLoad(() => {
    loadData()
})
</script>

<style lang="css">
page { background-color: #f8f9fa; }
.page { min-height: 100vh; }
.state-box { display: flex; flex-direction: column; align-items: center; padding-top: 200rpx; }
.state-text { font-size: 28rpx; color: #999; margin-bottom: 40rpx; }
.btn-retry { width: 240rpx; height: 72rpx; background: #4facfe; color: #fff; border-radius: 36rpx; font-size: 28rpx; border: none; line-height: 72rpx; }
.content-box { padding: 40rpx; }
.item { background: #fff; border-radius: 30rpx; padding: 40rpx; margin-bottom: 30rpx; box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.05); }
.item-top { display: flex; align-items: center; margin-bottom: 20rpx; }
.item-title { flex: 1; font-size: 36rpx; font-weight: 600; color: #333; }
.item-tag { padding: 6rpx 16rpx; border-radius: 20rpx; margin-left: 20rpx; }
.item-tag-text { font-size: 24rpx; color: #fff; }
.item-row { margin-bottom: 10rpx; }
.item-info { font-size: 24rpx; color: #999; }
.item-row-border { display: flex; justify-content: space-between; padding-top: 20rpx; border-top: 1px dashed #eee; margin-top: 20rpx; }
</style>
