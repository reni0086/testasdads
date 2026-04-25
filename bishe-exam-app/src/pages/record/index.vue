<template>
    <view class="record-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载...</text>
        </view>

        <!-- 记录列表 -->
        <view class="record-content" v-else>
            <view class="record-list" v-if="recordList.length > 0">
                <view class="record-item" v-for="(record, index) in recordList" :key="index">
                    <view class="record-header">
                        <text class="record-title">{{ record.title || '未知考试' }}</text>
                        <view class="record-status" :style="getStatusStyle(record.status)">
                            {{ record.status || '未知' }}
                        </view>
                    </view>
                    <view class="record-details">
                        <text class="label">得分:</text>
                        <text class="value"
                              :class="{ 'pass': (record.score || 0) >= (record.passScore || 0), 'fail': (record.score || 0) < (record.passScore || 0) }">
                            {{ record.score || 0 }}分
                        </text>
                    </view>
                    <view class="record-actions">
                        <button class="action-btn detail-btn" @click="handleResult(record)">查看考试结果</button>
                    </view>
                </view>
            </view>

            <view class="empty-record" v-else>
                <text class="empty-text">暂无考试记录</text>
            </view>
        </view>
    </view>
</template>

<script setup>
import {onMounted, ref} from 'vue'
import {selectMyExamEndRecord} from "@/pages/api/exam/eu";

const recordList = ref([])
const loading = ref(true)

onMounted(() => {
    selectMyExamEndRecord().then(res => {
        recordList.value = Array.isArray(res && res.data) ? res.data : []
        loading.value = false
    }).catch(() => {
        loading.value = false
    })
})

const handleResult = (record) => {
    if (!record.examId || !record.euId) {
        uni.showToast({ title: '记录数据不完整', icon: 'none' })
        return
    }
    uni.redirectTo({
        url: '/pages/exam/result?result=' + encodeURIComponent(JSON.stringify({
            examId: record.examId,
            euId: record.euId
        }))
    })
}

const getStatusStyle = (status) => {
    const styleMap = {
        '考试通过': 'background-color: #92fe9d; color: #333;',
        '考试未通过': 'background-color: #fc0b0b; color: #fff;'
    }
    return styleMap[status] || 'background-color: #999; color: #fff;'
}
</script>

<style lang="scss">
page {
    background-color: #f8f9fa;
}

.record-container {
    padding-top: 20px;
    min-height: 100vh;
}

.state-view {
    display: flex;
    align-items: center;
    justify-content: center;
    padding-top: 100px;

    .state-text {
        font-size: 14px;
        color: #999;
    }
}

.record-content {
    padding: 20px;

    .record-list {
        display: flex;
        flex-direction: column;
        gap: 15px;

        .record-item {
            background: white;
            border-radius: 15px;
            padding: 20px;
            box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);

            .record-header {
                display: flex;
                justify-content: space-between;
                align-items: center;
                margin-bottom: 15px;
                padding-bottom: 15px;
                border-bottom: 1px solid #eee;

                .record-title {
                    font-size: 18px;
                    font-weight: 600;
                    color: #333;
                    flex: 1;
                }

                .record-status {
                    font-size: 12px;
                    padding: 3px 8px;
                    border-radius: 10px;
                }
            }

            .record-details {
                margin-bottom: 20px;

                .label {
                    font-size: 14px;
                    color: #999;
                    margin-right: 8px;
                }

                .value {
                    font-size: 14px;
                    font-weight: 500;
                    color: #333;

                    &.pass {
                        color: #4caf50;
                    }

                    &.fail {
                        color: #f44336;
                    }
                }
            }

            .record-actions {
                display: flex;
                justify-content: flex-end;

                .action-btn {
                    height: 36px;
                    border-radius: 8px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    font-size: 14px;
                    padding: 0 20px;
                }

                .detail-btn {
                    background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
                    color: white;
                    border: none;
                }
            }
        }
    }

    .empty-record {
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        padding: 100px 0;

        .empty-text {
            font-size: 16px;
            color: #999;
        }
    }
}
</style>
