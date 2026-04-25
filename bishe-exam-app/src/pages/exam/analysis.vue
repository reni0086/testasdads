<template>
    <view class="analysis-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载...</text>
        </view>

        <!-- 加载失败 -->
        <view class="state-view" v-else-if="loadError">
            <text class="state-text">加载失败</text>
            <button class="retry-btn" @click="goBack">返回</button>
        </view>

        <!-- 解析内容 -->
        <view class="analysis-content" v-else>
            <!-- 考试结果分析 -->
            <view class="question-item" v-if="reportDetail.length">
                <view class="question-title" style="font-weight: 600; margin-bottom: 15px;">考试结果分析</view>
                <view class="options-list">
                    <view class="option-item" v-for="item in reportDetail" :key="item.difficultyLevel">
                        <view class="option-prefix">{{ item.difficultyLevel || '未知' }}</view>
                        <text class="option-text">
                            共{{ item.questionCount || 0 }}题，答对{{ item.correctCount || 0 }}题，正确率{{ item.accuracy || 0 }}%，失分{{ item.lostScore || 0 }}
                        </text>
                    </view>
                </view>
            </view>

            <!-- 无题目 -->
            <view class="state-view" v-if="!loading && questionList.length === 0">
                <text class="state-text">暂无答题记录</text>
            </view>

            <!-- 题目列表 -->
            <view class="question-item" v-for="(question, index) in questionList" :key="index">
                <view class="question-header">
                    <view class="question-type">{{ question.type || '未知题型' }}</view>
                </view>

                <view class="question-title">{{ question.title || '' }}</view>

                <!-- 单选题或判断题 -->
                <view class="options-list" v-if="question.type === '单选题' || question.type === '判断题'">
                    <view class="option-item"
                          v-for="(option, optionIndex) in getOptions(question)"
                          :key="optionIndex"
                          :class="getOptionClass(question, optionIndex)"
                    >
                        <view class="option-prefix">{{ optionPrefix[optionIndex] }}</view>
                        <text class="option-text">{{ option }}</text>
                    </view>
                </view>

                <!-- 多选题 -->
                <view class="options-list" v-else-if="question.type === '多选题'">
                    <view class="option-item"
                          v-for="(option, optionIndex) in getOptions(question)"
                          :key="optionIndex"
                          :class="getOptionClass(question, optionIndex)"
                    >
                        <view class="option-prefix">{{ optionPrefix[optionIndex] }}</view>
                        <text class="option-text">{{ option }}</text>
                    </view>
                </view>

                <view class="answer-section">
                    <view class="answer-label">正确答案: </view>
                    <view class="answer-content">{{ formatCorrectAnswer(question.correctAnswer) }}</view>
                </view>

                <view class="analysis-section" v-if="question.analysis">
                    <view class="answer-label">解析: </view>
                    <view class="answer-content">{{ question.analysis }}</view>
                </view>
            </view>
        </view>
    </view>
</template>

<script setup>
import {ref} from 'vue'
import {onLoad} from "@dcloudio/uni-app";

const questionList = ref([])
const reportDetail = ref([])
const optionPrefix = ['A', 'B', 'C', 'D']
const loading = ref(true)
const loadError = ref(false)
const currentExamId = ref(null)
const BASE_URL = 'http://10.99.161.44:8080'

const goBack = () => {
    uni.navigateBack()
}

const getOptions = (question) => {
    if (!question.options) return []
    if (typeof question.options === 'string') {
        return question.options.split(',')
    }
    if (Array.isArray(question.options)) {
        return question.options
    }
    return []
}

const getCorrectIndexes = (correctAnswer) => {
    if (!correctAnswer) return []
    if (typeof correctAnswer === 'string') {
        return correctAnswer.split(',').map(i => Number(i)).filter(i => !isNaN(i))
    }
    if (Array.isArray(correctAnswer)) {
        return correctAnswer.map(i => Number(i)).filter(i => !isNaN(i))
    }
    return []
}

const getUserIndexes = (userAnswer) => {
    if (!userAnswer && userAnswer !== 0) return []
    if (typeof userAnswer === 'string') {
        return userAnswer.split(',').map(i => Number(i)).filter(i => !isNaN(i))
    }
    if (typeof userAnswer === 'number') {
        return [userAnswer]
    }
    if (Array.isArray(userAnswer)) {
        return userAnswer.map(i => Number(i)).filter(i => !isNaN(i))
    }
    return []
}

const getOptionClass = (question, optionIndex) => {
    const correctIndexes = getCorrectIndexes(question.correctAnswer)
    const userIndexes = getUserIndexes(question.userAnswer)
    const isCorrect = correctIndexes.includes(optionIndex)
    const isSelected = userIndexes.includes(optionIndex)

    if (isCorrect) return 'correct'
    if (isSelected && !isCorrect) return 'wrong selected'
    if (isSelected) return 'selected'
    return ''
}

const formatCorrectAnswer = (correctAnswer) => {
    if (!correctAnswer) return '未知'
    const indexes = getCorrectIndexes(correctAnswer)
    return indexes.map(i => optionPrefix[i] || i).join(',')
}

const apiGet = (path) => new Promise(resolve => {
    const token = uni.getStorageSync('App-Token') || ''
    uni.request({
        url: BASE_URL + path,
        method: 'GET',
        header: { 'Authorization': 'Bearer ' + token },
        timeout: 10000,
        success: (res) => {
            if (res.statusCode === 200 && res.data) resolve(res.data.data || res.data)
            else resolve(null)
        },
        fail: () => resolve(null)
    })
})

onLoad((options) => {
    if (!options.examId) {
        loading.value = false
        loadError.value = true
        return
    }
    currentExamId.value = options.examId
    loading.value = true
    loadError.value = false

    Promise.all([
        apiGet('/exam/er/selectErListByExamIdAndUserId/' + options.examId),
        apiGet('/exam/er/report/user/' + options.examId)
    ]).then(results => {
        const [erData, reportData] = results
        questionList.value = Array.isArray(erData) ? erData : []
        reportDetail.value = (reportData && reportData.detail) ? reportData.detail : []
        loading.value = false
    }).catch(() => {
        loading.value = false
        loadError.value = true
    })
})
</script>

<style lang="scss">
page {
  background-color: #f8f9fa;
}

.analysis-container {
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

.analysis-content {
    padding: 20px;

    .question-item {
        background: white;
        border-radius: 10px;
        padding: 20px;
        margin-bottom: 20px;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);

        .question-header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 15px;

            .question-type {
                display: inline-block;
                padding: 4px 12px;
                background: linear-gradient(90deg, #4facfe, #00f2fe);
                color: white;
                font-size: 12px;
                border-radius: 15px;
            }
        }

        .question-title {
            font-size: 16px;
            color: #333;
            margin-bottom: 20px;
            line-height: 1.5;
        }

        .options-list {
            margin-bottom: 20px;

            .option-item {
                display: flex;
                align-items: center;
                padding: 12px 15px;
                margin-bottom: 10px;
                background: #f8f9fa;
                border-radius: 8px;

                &.correct {
                    background: #e8f5e9;
                    border: 1px solid #4caf50;
                }

                &.wrong {
                    background: #ffebee;
                    border: 1px solid #f44336;
                }

                &.selected {
                    background: #e3f2fd;
                    border: 1px solid #4facfe;
                }

                .option-prefix {
                    width: 26px;
                    height: 26px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    background: #e9ecef;
                    border-radius: 50%;
                    font-weight: 500;
                    font-size: 12px;
                    margin-right: 12px;
                    flex-shrink: 0;
                }

                .option-text {
                    flex: 1;
                    font-size: 14px;
                    line-height: 1.5;
                    color: #555;
                }
            }
        }

        .answer-section {
            display: flex;
            align-items: flex-start;
            padding: 15px;
            background: #f1f8ff;
            border-radius: 8px;
            margin-bottom: 15px;

            .answer-label {
                font-size: 14px;
                color: #333;
                font-weight: 500;
                margin-right: 10px;
                white-space: nowrap;
            }

            .answer-content {
                font-size: 14px;
                color: #555;
                flex: 1;
            }
        }

        .analysis-section {
            padding: 15px;
            background: #fff8e1;
            border-radius: 8px;

            .answer-label {
                font-size: 14px;
                color: #333;
                font-weight: 500;
                margin-bottom: 5px;
            }

            .answer-content {
                font-size: 14px;
                color: #555;
                line-height: 1.6;
            }
        }
    }
}
</style>
