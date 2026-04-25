import request from '@/utils/request'

export function listCheatRecord(query) {
  return request({
    url: '/exam/cheatRecord/list',
    method: 'get',
    params: query
  })
}

export function getCheatRecord(euId) {
  return request({
    url: '/exam/cheatRecord/' + euId,
    method: 'get'
  })
}

export function updateCheatRecord(data) {
  return request({
    url: '/exam/cheatRecord',
    method: 'put',
    data: data
  })
}

export function delCheatRecord(euId) {
  return request({
    url: '/exam/cheatRecord/' + euId,
    method: 'delete'
  })
}
