import { defineStore } from 'pinia'
import config from '@/config'
import storage from '@/utils/storage'
import constant from '@/utils/constant'
import { login as apiLogin, logout as apiLogout, getInfo as apiGetInfo } from '@/api/login'
import { getToken, setToken, removeToken } from '@/utils/auth'
import profile from '@/static/images/profile.jpg';

const baseUrl = config.baseUrl
const isCloud = config.isCloud

const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    id: '',
    name: storage.get(constant.name) || '',
    avatar: storage.get(constant.avatar) || profile,
    roles: storage.get(constant.roles) || [],
    permissions: storage.get(constant.permissions) || []
  }),
  actions: {
    // 登录
    async login(userInfo) {
      const { username, password, code, uuid } = userInfo
      const res = await apiLogin(username.trim(), password, code, uuid)
      if (!res || res.data === null) {
        throw new Error('登录失败，服务不可用')
      }
		if(isCloud){
			setToken(res.data.access_token)
			this.token = res.data.access_token
		}else{
			const token = res.data && res.data.token ? res.data.token : ''
			setToken(token)
			this.token = token
		}
        return res
    },

    // 获取用户信息
    async getInfo() {
      try {
        const res = await apiGetInfo()
        const user = res.user || {}
        let avatar = ''
		if(isCloud){
			avatar = user.avatar ? user.avatar : profile
		}else{
		//否则
			avatar = user.avatar ? `${baseUrl}${user.avatar}` : profile
		}
        const username = user.userName || ''
        this.id = user.userId
        this.name = username
        this.avatar = avatar
        if (res.roles && res.roles.length > 0) {
          this.roles = res.roles
          this.permissions = res.permissions
        } else {
          this.roles = ['ROLE_DEFAULT']
          this.permissions = []
        }
        return res
      } catch (error) {
        throw error
      }
    },

    // 退出系统
    async logOut() {
      try {
        await apiLogout(this.token)
        this.token = ''
        this.roles = []
        this.permissions = []
        removeToken()
        storage.clean()
      } catch (error) {
        throw error
      }
    }
  },
})

export default useUserStore
