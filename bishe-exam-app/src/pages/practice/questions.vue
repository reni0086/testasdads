<template>
    <view class="questions-container">
        <!-- 页面头部 -->
        <view class="header-section">
            <view class="progress">
                <text class="progress-text">{{ currentIndex + 1 }} / {{ questionList.length }}</text>
            </view>
            <view class="timer">
                <text class="time-text">{{ formatTime }}</text>
            </view>
        </view>

        <!-- 进度条 -->
        <view class="progress-bar-container">
            <view class="progress-bar">
                <view class="progress-fill" :style="{ width: progressPercent + '%' }"/>
            </view>
        </view>

        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载题目...</text>
        </view>

        <!-- 无题目 -->
        <view class="state-view" v-else-if="!loading && questionList.length === 0">
            <text class="state-text">该分类暂无题目</text>
            <button class="retry-btn" @click="goBack">返回</button>
        </view>

        <!-- 题目内容 -->
        <view class="question-content" v-else-if="currentQuestion">
            <view class="question-info">
                <view class="question-type">{{ currentQuestion.type || '未知题型' }}</view>
                <view class="question-title">{{ currentQuestion.title || '' }}</view>
            </view>

            <!-- 单选题/判断题 -->
            <view class="options-list" v-if="currentQuestion.type === '单选题' || currentQuestion.type === '判断题'">
                <view class="option-item"
                      v-for="(option, index) in currentQuestion.options"
                      :key="index"
                      :class="getOptionClass(index)"
                      @click="selectOption(index)"
                >
                    <view class="option-prefix">{{ optionPrefix[index] || '' }}</view>
                    <text class="option-text">{{ option || '' }}</text>
                </view>
            </view>

            <!-- 多选题 -->
            <view class="options-list" v-else-if="currentQuestion.type === '多选题'">
                <view class="option-item"
                      v-for="(option, index) in currentQuestion.options"
                      :key="index"
                      :class="getMultiOptionClass(index)"
                      @click="toggleOption(index)"
                >
                    <view class="option-prefix">{{ optionPrefix[index] || '' }}</view>
                    <text class="option-text">{{ option || '' }}</text>
                </view>
            </view>
        </view>

        <!-- 操作按钮 -->
        <view class="action-buttons" v-if="!loading && questionList.length > 0">
            <button class="btn prev-btn" v-if="currentIndex > 0" @click="prevQuestion">上一题</button>
            <button class="btn submit-btn" v-if="!showAnswer && hasSelected" @click="submitAnswer">提交答案</button>
            <button class="btn next-btn" v-if="showAnswer" @click="nextQuestion">
                {{ currentIndex === questionList.length - 1 ? '完成练习' : '下一题' }}
            </button>
        </view>
    </view>
</template>

<script setup>
import {ref, computed} from 'vue'
import {onLoad, onUnload} from '@dcloudio/uni-app'
import {selectAllListByCategoryId} from "@/pages/api/exam/questions";
import {convertQuestions} from "@/utils/huacai";

const optionPrefix = ['A', 'B', 'C', 'D']
const questionList = ref([])
const currentIndex = ref(0)
const selectedOption = ref(null)
const selectedOptions = ref([])
const showAnswer = ref(false)
let timerInterval = null
const timer = ref(0)
const loading = ref(true)
const categoryId = ref(null)

const hasSelected = computed(() => {
    if (!currentQuestion.value) return false
    if (currentQuestion.value.type === '多选题') {
        return selectedOptions.value.length > 0
    }
    return selectedOption.value !== null
})

const currentQuestion = computed(() => {
    return questionList.value[currentIndex.value]
})

const progressPercent = computed(() => {
    if (questionList.value.length === 0) return 0
    return ((currentIndex.value + 1) / questionList.value.length) * 100
})

const formatTime = computed(() => {
    const minutes = Math.floor(timer.value / 60)
    const seconds = timer.value % 60
    return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`
})

const goBack = () => {
    uni.navigateBack()
}

const getOptionClass = (index) => {
    const q = currentQuestion.value
    if (!q || !q.answer) return ''
    const correctSet = new Set(q.answer)
    const isCorrect = correctSet.has(index)
    const isSelected = selectedOption.value === index

    if (showAnswer.value) {
        if (isCorrect) return 'correct'
        if (isSelected && !isCorrect) return 'wrong selected'
        if (isSelected) return 'selected'
        return ''
    }
    if (isSelected) return 'selected'
    return ''
}

const getMultiOptionClass = (index) => {
    const q = currentQuestion.value
    if (!q || !q.answer) return ''
    const correctSet = new Set(q.answer)
    const isCorrect = correctSet.has(index)
    const isSelected = selectedOptions.value.includes(index)

    if (showAnswer.value) {
        if (isCorrect) return 'correct'
        if (isSelected && !isCorrect) return 'wrong selected'
        if (isSelected) return 'selected'
        return ''
    }
    if (isSelected) return 'selected'
    return ''
}

const loadQuestions = (id) => {
    loading.value = true
    selectAllListByCategoryId(id).then(res => {
        questionList.value = convertQuestions(res.data) || []
        loading.value = false
    }).catch(() => {
        loading.value = false
    })
}

const selectOption = (index) => {
    if (!showAnswer.value && currentQuestion.value &&
        (currentQuestion.value.type === '单选题' || currentQuestion.value.type === '判断题')) {
        selectedOption.value = index
    }
}

const toggleOption = (index) => {
    if (!showAnswer.value && currentQuestion.value && currentQuestion.value.type === '多选题') {
        const i = selectedOptions.value.indexOf(index)
        if (i === -1) {
            selectedOptions.value.push(index)
        } else {
            selectedOptions.value.splice(i, 1)
        }
        selectedOptions.value = [...selectedOptions.value]
    }
}

const startTimer = () => {
    timerInterval = setInterval(() => {
        timer.value++
    }, 1000)
}

const prevQuestion = () => {
    if (currentIndex.value > 0) {
        currentIndex.value--
        resetQuestion()
    }
}

const nextQuestion = () => {
    if (currentIndex.value < questionList.value.length - 1) {
        currentIndex.value++
        resetQuestion()
    } else {
        uni.showToast({ title: '练习完成', icon: 'success' })
        setTimeout(() => {
            uni.redirectTo({ url: '/pages/practice/index' })
        }, 1500)
    }
}

const submitAnswer = () => {
    showAnswer.value = true
}

const resetQuestion = () => {
    selectedOption.value = null
    selectedOptions.value = []
    showAnswer.value = false
}

onLoad((options) => {
    if (!options.id) {
        loading.value = false
        return
    }
    categoryId.value = options.id
    loadQuestions(options.id)
    startTimer()
})

onUnload(() => {
    if (timerInterval) clearInterval(timerInterval)
})
</script>

<style lang="scss">
page {
    background-color: #f8f9fa;
}

.questions-container {
    display: flex;
    flex-direction: column;
    min-height: 100vh;
}

.header-section {
    background: white;
    padding: 15px 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);

    .progress .progress-text {
        font-size: 16px;
        font-weight: 500;
        color: #333;
    }

    .timer {
        background: #fff5f5;
        padding: 5px 10px;
        border-radius: 20px;
        .time-text {
            font-size: 14px;
            font-weight: 500;
            color: #ff6b6b;
        }
    }
}

.progress-bar-container {
    padding: 0 20px;
    background: white;

    .progress-bar {
        height: 4px;
        background: #e9ecef;
        border-radius: 2px;
        overflow: hidden;

        .progress-fill {
            height: 100%;
            background: linear-gradient(90deg, #4facfe, #00f2fe);
            transition: width 0.3s ease;
        }
    }
}

.state-view {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 20px;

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

.question-content {
    flex: 1;
    padding: 20px;
    overflow-y: auto;

    .question-info {
        margin-bottom: 25px;

        .question-type {
            display: inline-block;
            font-size: 12px;
            padding: 4px 10px;
            border-radius: 15px;
            background: linear-gradient(135deg, #4facfe, #00f2fe);
            color: white;
            margin-bottom: 15px;
        }

        .question-title {
            font-size: 18px;
            font-weight: 500;
            color: #333;
            line-height: 1.5;
        }
    }

    .options-list {
        .option-item {
            display: flex;
            align-items: center;
            padding: 15px;
            margin-bottom: 15px;
            background: white;
            border-radius: 10px;
            border: 1px solid #eee;

            &.selected { border-color: #4facfe; background: rgba(79, 172, 254, 0.1); }
            &.correct { border-color: #4caf50; background: rgba(76, 175, 80, 0.1); }
            &.wrong { border-color: #f44336; background: rgba(244, 67, 54, 0.1); }

            .option-prefix {
                width: 24px;
                height: 24px;
                display: flex;
                align-items: center;
                justify-content: center;
                border-radius: 50%;
                background: #f1f3f4;
                font-size: 14px;
                font-weight: 500;
                margin-right: 15px;
            }

            .option-text {
                flex: 1;
                font-size: 16px;
                color: #333;
                line-height: 1.4;
            }
        }
    }
}

.action-buttons {
    display: flex;
    padding: 20px;
    background: white;
    border-top: 1px solid #eee;

    .btn {
        flex: 1;
        height: 45px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-radius: 10px;
        font-size: 16px;
        font-weight: 500;
        border: none;

        &.prev-btn { background: #f1f3f4; color: #333; margin-right: 10px; }
        &.submit-btn { background: linear-gradient(135deg, #ff9a9e, #fad0c4); color: white; margin-left: 10px; }
        &.next-btn { background: linear-gradient(135deg, #4facfe, #00f2fe); color: white; margin-left: 10px; }
    }
}
</style>
