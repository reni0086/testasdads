<script>
import config from './config'
// #ifdef H5
import { getToken } from '@/utils/auth'
// #endif

export default {
  data() {
    return {
      globalConfig: config,
      isInExam: false,
      examId: null
    }
  },
  onLaunch: function () {
    console.log('[App] onLaunch')
    try {
      const app = getApp()
      if (!app) {
        console.error('[App] getApp() returned undefined')
        return
      }
      app.globalData = app.globalData || {}
      app.globalData.config = config
      app.globalData.currentExamId = null
      app.globalData.isExamMonitoring = false
    } catch (e) {
      console.error('[App] onLaunch init error:', e)
    }

    // #ifdef H5
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login' })
    }
    // #endif

    // #ifdef MP-WEIXIN
    this._setupWxListeners()
    // #endif
  },

  onShow: function () {
    console.log('[App] onShow')
    try {
      // #ifdef MP-WEIXIN
      if (this._wxAppShowHandler) {
        this._wxAppShowHandler()
      }
      // #endif
    } catch (e) {
      console.error('[App] onShow error:', e)
    }
  },

  onHide: function () {
    console.log('[App] onHide')
    try {
      // #ifdef MP-WEIXIN
      const app = getApp()
      if (app && app.globalData && app.globalData.currentExamId) {
        this.reportLeave()
      }
      // #endif
    } catch (e) {
      console.error('[App] onHide error:', e)
    }
  },

  methods: {
    _setupWxListeners() {
      try {
        console.log('[App] setup wx listeners')
        wx.onAppHide((res) => {
          console.log('[App] wx.onAppHide', res)
          try {
            const app = getApp()
            if (app && app.globalData && app.globalData.currentExamId) {
              this.reportLeave()
            }
          } catch (e) {
            console.error('[App] onAppHide inner error:', e)
          }
        })
        wx.onAppShow((res) => {
          console.log('[App] wx.onAppShow', res)
        })
      } catch (e) {
        console.error('[App] setup wx listeners error:', e)
      }
    },

    reportLeave() {
      try {
        const app = getApp()
        if (!app || !app.globalData) {
          console.error('[App] getApp() or globalData is undefined')
          return
        }

        const examId = app.globalData.currentExamId
        if (!examId) {
          console.log('[App] examId 为空，跳过')
          return
        }

        let token = null
        try {
          token = uni.getStorageSync('uni_id_token')
          if (!token) token = uni.getStorageSync('token')
        } catch (e) {
          console.error('[App] 获取token失败:', e)
        }

        wx.request({
          url: 'http://10.99.161.44:8080/exam/er/behavior/report',
          method: 'POST',
          header: {
            'Content-Type': 'application/json',
            'Authorization': token ? 'Bearer ' + token : ''
          },
          data: { examId: examId, eventType: 'LEAVE_PAGE' },
          success: (res) => {
            console.log('[App] 上报成功:', JSON.stringify(res.data))
            if (res.data && res.data.code === 200) {
              const data = res.data.data || {}
              console.log('[App] data.euId:', data.euId, 'terminated:', data.terminated)
              if (data.terminated) {
                if (app && app.globalData) app.globalData.currentExamId = null
                const resultData = JSON.stringify({ examId: examId, euId: data.euId || '' })
                console.log('[App] terminated, storing result:', resultData)
                uni.setStorageSync('examSubmitResult', resultData)
                uni.reLaunch({ url: '/pages/exam/result?from=submit' })
              } else {
                const leaveCount = data.leaveCount || 0
                const threshold = data.threshold || 3
                uni.showToast({
                  title: '已记录离开: ' + leaveCount + '/' + threshold,
                  icon: 'none',
                  duration: 2000
                })
              }
            }
          },
          fail: (err) => {
            console.error('[App] 上报失败:', JSON.stringify(err))
          }
        })
      } catch (e) {
        console.error('[App] reportLeave error:', e)
      }
    }
  }
}
</script>

<style lang="scss">
@import '@/static/scss/index.scss';
</style>
