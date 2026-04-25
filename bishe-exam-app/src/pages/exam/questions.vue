<template>
    <view class="questions-container">
        <!-- 页面头部 -->
        <view class="header-section">
            <view class="progress">
                <text class="progress-text">{{ currentIndex + 1 }} / {{ questionListLen }}</text>
            </view>
            <view class="timer">
                <text class="time-text">{{ formattedTime }}</text>
            </view>
        </view>

        <!-- 进度条 -->
        <view class="progress-bar-container">
            <view class="progress-bar">
                <view class="progress-fill" :style="{ width: progressPct + '%' }"/>
            </view>
        </view>

        <!-- 加载中 -->
        <view class="state-view" v-if="isLoading">
            <text class="state-text">正在加载题目...</text>
        </view>

        <!-- 加载失败 -->
        <view class="state-view" v-else-if="hasError">
            <text class="state-text">{{ errorMsg }}</text>
            <button class="retry-btn" @click="reload">重试</button>
        </view>

        <!-- 无题目 -->
        <view class="state-view" v-else-if="questionListLen === 0">
            <text class="state-text">该考试暂无题目</text>
            <button class="retry-btn" @click="goBack">返回</button>
        </view>

        <!-- 题目内容 -->
        <view class="question-content" v-else>
            <!-- 题型 -->
            <view class="question-info">
                <view class="question-type">{{ qType }}</view>
                <view class="question-title">{{ qTitle }}</view>
            </view>

            <!-- 选项列表 -->
            <view class="options-list">
                <view
                    v-for="(opt, idx) in qOptions"
                    :key="idx"
                    class="option-item"
                    :class="{ selected: isOptionSelected(idx) }"
                    @click="onOptionClick(idx)"
                >
                    <view class="option-prefix">{{ getOptionPrefix(idx) }}</view>
                    <text class="option-text">{{ opt }}</text>
                </view>
            </view>
        </view>

        <!-- 操作按钮 -->
        <view class="action-buttons" v-if="!isLoading && !hasError && questionListLen > 0">
            <button class="btn prev-btn" v-if="currentIndex > 0" @click="onPrev">上一题</button>
            <button class="btn next-btn" @click="onNext">{{ isLastQuestion ? '完成考试' : '下一题' }}</button>
        </view>
    </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onBackPress, onHide, onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { convertQuestions } from '@/utils/huacai'

const OPTION_PREFIX = ['A', 'B', 'C', 'D']
const BASE_URL = 'http://10.99.161.44:8080'
const getToken = () => uni.getStorageSync('App-Token') || ''

const apiGet = (path, timeout = 10000) => new Promise(resolve => {
    uni.request({
        url: BASE_URL + path,
        method: 'GET',
        header: { 'Authorization': 'Bearer ' + getToken() },
        timeout,
        success: (res) => {
            if (res.statusCode === 200 && res.data) {
                resolve(res.data.data || res.data)
            } else {
                resolve(null)
            }
        },
        fail: () => resolve(null)
    })
})

const apiPost = (path, data, timeout = 15000) => new Promise(resolve => {
    uni.request({
        url: BASE_URL + path,
        method: 'POST',
        header: { 'Authorization': 'Bearer ' + getToken(), 'Content-Type': 'application/json' },
        data,
        timeout,
        success: (res) => {
            console.log('[apiPost] response:', JSON.stringify(res.data))
            if (res.statusCode === 200 && res.data) {
                resolve(res.data)
            } else {
                resolve(null)
            }
        },
        fail: (err) => {
            console.log('[apiPost] fail:', JSON.stringify(err))
            resolve(null)
        }
    })
})

// ---- 状态 ----
const examId = ref('')
const currentIndex = ref(0)
const questionList = ref([])
const isLoading = ref(true)
const hasError = ref(false)
const errorMsg = ref('')
const countdownSeconds = ref(0)
const isExamFinished = ref(false)
const selectedAnswers = ref([])
let timerInterval = null
let leaveCount = 0 // 切屏次数计数器

// ---- 计算属性 ----
const questionListLen = computed(() => questionList.value ? questionList.value.length : 0)

const getOptionPrefix = (idx) => OPTION_PREFIX[idx] || ''

const currentQ = computed(() => {
    const list = questionList.value
    const idx = currentIndex.value
    if (!list || !list.length || idx < 0 || idx >= list.length) return null
    return list[idx]
})

const qType = computed(() => {
    const q = currentQ.value
    if (!q) return ''
    const t = q.type
    if (t === '单选题' || t === '多选题' || t === '判断题') return t
    return String(t || '')
})

const qTitle = computed(() => {
    const q = currentQ.value
    if (!q) return ''
    return String(q.title || '')
})

const qOptions = computed(() => {
    const q = currentQ.value
    if (!q) return []
    const opts = q.options
    if (Array.isArray(opts)) return opts
    if (typeof opts === 'string' && opts) return opts.split(',')
    return []
})

const isSingleOrJudge = computed(() => {
    const t = qType.value
    return t === '单选题' || t === '判断题'
})

const isMulti = computed(() => qType.value === '多选题')

const isLastQuestion = computed(() => currentIndex.value === questionListLen.value - 1)

const progressPct = computed(() => {
    const len = questionListLen.value
    if (!len) return 0
    return ((currentIndex.value + 1) / len) * 100
})

const formattedTime = computed(() => {
    const s = countdownSeconds.value
    const m = Math.floor(s / 60)
    const sec = s % 60
    return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
})

// ---- 选择逻辑 ----
const isOptionSelected = (idx) => {
    if (isSingleOrJudge.value) {
        return selectedAnswers.value[currentIndex.value] === idx
    }
    if (isMulti.value) {
        const arr = selectedAnswers.value[currentIndex.value]
        return Array.isArray(arr) && arr.includes(idx)
    }
    return false
}

const onOptionClick = (idx) => {
    if (!currentQ.value) return
    if (isSingleOrJudge.value) {
        selectedAnswers.value[currentIndex.value] = idx
    } else if (isMulti.value) {
        if (!Array.isArray(selectedAnswers.value[currentIndex.value])) {
            selectedAnswers.value[currentIndex.value] = []
        }
        const arr = selectedAnswers.value[currentIndex.value]
        const pos = arr.indexOf(idx)
        if (pos === -1) arr.push(idx)
        else arr.splice(pos, 1)
    }
}

// ---- 导航 ----
const onPrev = () => {
    if (currentIndex.value > 0) currentIndex.value--
}

const onNext = () => {
    if (currentIndex.value < questionListLen.value - 1) {
        currentIndex.value++
    } else {
        confirmSubmit()
    }
}

// ---- 计时器 ----
const startTimer = () => {
    timerInterval = setInterval(() => {
        if (countdownSeconds.value > 0) {
            countdownSeconds.value--
        }
        if (countdownSeconds.value <= 0 && !isExamFinished.value) {
            doSubmit(true)
        }
    }, 1000)
}

// ---- 交卷 ----
const buildPayload = () => {
    return questionList.value.map((q, idx) => {
        const ans = selectedAnswers.value[idx]
        let fmt
        if (ans === undefined || ans === null) {
            fmt = '未作答'
        } else if (Array.isArray(ans)) {
            fmt = ans.length === 0 ? '未作答' : [...ans].sort().join(',')
        } else {
            fmt = String(ans)
        }
        const questionId = q && q.questionId ? q.questionId : (q && q.eqId ? q.eqId : '')
        return { examId: examId.value, questionId: questionId, userAnswer: fmt }
    })
}

const doSubmit = (timeout = false) => {
    if (isExamFinished.value) return
    isExamFinished.value = true
    clearInterval(timerInterval)
    const app = getApp()
    if (app && app.globalData) app.globalData.currentExamId = null

    uni.showLoading({ title: '提交中...', mask: true })
    const token = uni.getStorageSync('App-Token') || ''
    uni.request({
        url: 'http://10.99.161.44:8080/exam/er/completeExam',
        method: 'POST',
        header: {
            'Authorization': 'Bearer ' + token,
            'Content-Type': 'application/json'
        },
        data: buildPayload(),
        timeout: 15000,
        success: (res) => {
            uni.hideLoading()
            console.log('[questions] submit response:', JSON.stringify(res.data))
            if (res.statusCode === 200 && res.data && res.data.code === 200) {
                const rawData = res.data.data
                console.log('[questions] rawData:', JSON.stringify(rawData))
                const euId = (rawData && rawData.euId) ? rawData.euId : rawData
                console.log('[questions] parsed euId:', euId)
                uni.reLaunch({ url: '/pages/exam/result?examId=' + examId.value + '&euId=' + euId })
                if (timeout) uni.showToast({ title: '考试超时，已自动交卷', icon: 'none' })
            } else {
                isExamFinished.value = false
                const errMsg = (res.data && res.data.msg) ? res.data.msg : '提交失败，请重试'
                uni.showToast({ title: errMsg, icon: 'none' })
            }
        },
        fail: () => {
            uni.hideLoading()
            isExamFinished.value = false
            uni.showToast({ title: '网络错误，提交失败', icon: 'none' })
        }
    })
}

const confirmSubmit = () => {
    uni.showModal({
        title: '提交确认',
        content: '确认提交试卷？提交后无法修改答案。',
        showCancel: true,
        success: res => { if (res.confirm) doSubmit(false) }
    })
}

// ---- 重试 & 返回 ----
const reload = () => {
    if (!examId.value) return
    isLoading.value = true
    hasError.value = false
    errorMsg.value = ''
    apiGet('/exam/eq/selectExamQuestionsListByExamId/' + examId.value).then(data => {
        if (data) {
            questionList.value = convertQuestions(data) || []
        } else {
            hasError.value = true
            errorMsg.value = '获取题目失败'
        }
        isLoading.value = false
    })
}

const goBack = () => {
    uni.navigateBack()
}

// ---- 生命周期 ----
onLoad((options) => {
    const id = options && options.id
    if (!id) {
        uni.showToast({ title: '参数错误', icon: 'none' })
        isLoading.value = false
        hasError.value = true
        errorMsg.value = '参数错误'
        return
    }

    examId.value = id
    isLoading.value = true
    hasError.value = false
    errorMsg.value = ''
    countdownSeconds.value = 3600

    console.log('[questions] onLoad, examId:', id)

    // 加载考试信息（获取时长）
    apiGet('/exam/exam/' + id).then(data => {
        if (data) {
            const time = Number(data.time || 1)
            countdownSeconds.value = Math.floor(time * 3600)
        } else {
            countdownSeconds.value = 3600
        }
    })

    // 加载题目列表
    apiGet('/exam/eq/selectExamQuestionsListByExamId/' + id).then(data => {
        if (data) {
            questionList.value = convertQuestions(data) || []
        } else {
            questionList.value = []
            hasError.value = true
            errorMsg.value = '获取题目失败，请重试'
        }
        isLoading.value = false
    })

    // 启动计时器
    startTimer()

    // 通知 App 开始监控考试
    const app = getApp()
    if (app && app.globalData) app.globalData.currentExamId = id
})

onBackPress(() => {
    if (isExamFinished.value) return false
    uni.showModal({
        title: '离开考试',
        content: '离开此界面将结束考试，是否继续？',
        success: async res => {
            if (res.confirm) {
                let navigated = false
                try {
                    const resp = await apiPost('/exam/er/behavior/report', { examId: examId.value, eventType: 'LEAVE_PAGE' })
                    const data = resp && resp.data ? resp.data : {}
                    if (data.terminated) {
                        isExamFinished.value = true
                        clearInterval(timerInterval)
                        uni.reLaunch({ url: '/pages/exam/result?examId=' + examId.value + '&euId=' + (data.euId || 0) + '&terminated=1' })
                        navigated = true
                    }
                } catch (e) { /* ignore */ }
                if (!navigated) uni.navigateBack()
            }
        }
    })
    return true
})

onHide(() => {
    if (isExamFinished.value || !examId.value) return
    leaveCount++
    console.log('[questions] onHide triggered - tab switch detected, leaveCount:', leaveCount)

    // 切屏 1 次：直接终止考试
    isExamFinished.value = true
    clearInterval(timerInterval)
    uni.showToast({ title: '检测到切屏，考试已强制终止', icon: 'none', duration: 1500 })
    console.log('[questions] onHide: redirecting to result page')
    apiPost('/exam/er/behavior/report', { examId: examId.value, eventType: 'LEAVE_PAGE' })
    uni.reLaunch({ url: '/pages/exam/result?examId=' + examId.value + '&euId=0&terminated=1' })
})

onShow(() => {
    if (!examId.value) return
    console.log('[questions] onShow triggered, isExamFinished:', isExamFinished.value)
    // 已被强制终止，切屏回来时自动跳转结果页
    if (isExamFinished.value) {
        console.log('[questions] onShow: redirecting to result page (terminated)')
        uni.reLaunch({ url: '/pages/exam/result?examId=' + examId.value + '&euId=0&terminated=1' })
        return
    }
    if (leaveCount > 0) {
        apiPost('/exam/er/behavior/report', { examId: examId.value, eventType: 'BACK_PAGE' }).catch(() => {})
    }
})

onUnload(() => {
    if (timerInterval) clearInterval(timerInterval)
})
</script>

<style lang="scss">
page { background-color: #f8f9fa; }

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
        text-align: center;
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
            &.selected {
                border-color: #4facfe;
                background: rgba(79, 172, 254, 0.1);
            }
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
        &.prev-btn {
            background: #f1f3f4;
            color: #333;
            margin-right: 10px;
        }
        &.next-btn {
            background: linear-gradient(135deg, #4facfe, #00f2fe);
            color: white;
            margin-left: 10px;
        }
    }
}
</style>
