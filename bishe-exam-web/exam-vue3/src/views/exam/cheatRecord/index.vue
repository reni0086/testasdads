<template>
    <div class="app-container">
        <!-- 顶部搜索 -->
        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
            <el-form-item label="考试标题" prop="examTitle">
                <el-input
                        v-model="queryParams.examTitle"
                        placeholder="请输入考试标题"
                        clearable
                        @keyup.enter="handleQuery"
                />
            </el-form-item>
            <el-form-item label="用户名" prop="userName">
                <el-input
                        v-model="queryParams.userName"
                        placeholder="请输入用户名"
                        clearable
                        @keyup.enter="handleQuery"
                />
            </el-form-item>
            <el-form-item label="是否舞弊" prop="isCheat">
                <el-select style="width: 160px;" v-model="queryParams.isCheat" placeholder="全部" clearable>
                    <el-option :key="''" label="全部" :value="''" />
                    <el-option :key="1" label="是" :value="1" />
                    <el-option :key="0" label="否" :value="0" />
                </el-select>
            </el-form-item>
            <el-form-item label="是否超时" prop="isTimeout">
                <el-select style="width: 160px;" v-model="queryParams.isTimeout" placeholder="全部" clearable>
                    <el-option :key="''" label="全部" :value="''" />
                    <el-option :key="1" label="是" :value="1" />
                    <el-option :key="0" label="否" :value="0" />
                </el-select>
            </el-form-item>
            <el-form-item label="考试状态" prop="status">
                <el-select style="width: 160px;" v-model="queryParams.status" placeholder="全部" clearable>
                    <el-option
                            v-for="dict in exam_status"
                            :key="dict.value"
                            :label="dict.label"
                            :value="dict.value"
                    />
                </el-select>
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <!-- 顶部按钮 -->
        <el-row :gutter="10" class="mb8">
            <el-col :span="1.5">
                <el-button
                        type="warning"
                        plain
                        icon="Download"
                        @click="handleExport"
                        v-hasPermi="['exam:cheatRecord:export']"
                >导出
                </el-button>
            </el-col>
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <!-- 表格 -->
        <el-table
                border
                v-loading="loading"
                :data="cheatRecordList"
                @selection-change="handleSelectionChange"
        >
            <el-table-column type="selection" width="55" align="center"/>
            <el-table-column label="序号" align="center" type="index" :index="indexMethod" width="60"/>
            <el-table-column label="考试标题" align="center" prop="examTitle" min-width="160" show-overflow-tooltip/>
            <el-table-column label="用户名" align="center" prop="userName" width="100"/>
            <el-table-column label="状态" align="center" prop="status" width="100">
                <template #default="scope">
                    <dict-tag :options="exam_status" :value="scope.row.status"/>
                </template>
            </el-table-column>
            <el-table-column label="开始时间" align="center" prop="startTime" width="160">
                <template #default="scope">
                    <span v-if="scope.row.startTime">{{ parseTime(scope.row.startTime) }}</span>
                    <span v-else>-</span>
                </template>
            </el-table-column>
            <el-table-column label="交卷时间" align="center" prop="submitTime" width="160">
                <template #default="scope">
                    <span v-if="scope.row.submitTime">{{ parseTime(scope.row.submitTime) }}</span>
                    <span v-else>-</span>
                </template>
            </el-table-column>
            <el-table-column label="考试耗时" align="center" prop="durationSeconds" width="100">
                <template #default="scope">
                    <span v-if="scope.row.durationSeconds">{{ formatDuration(scope.row.durationSeconds) }}</span>
                    <span v-else>-</span>
                </template>
            </el-table-column>
            <el-table-column label="离开次数" align="center" prop="leaveCount" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.leaveCount > 0 ? 'warning' : 'info'">
                        {{ scope.row.leaveCount ?? 0 }} 次
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="是否超时" align="center" prop="isTimeout" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.isTimeout ? 'danger' : 'success'">
                        {{ scope.row.isTimeout ? '是' : '否' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="是否舞弊" align="center" prop="isCheat" width="80">
                <template #default="scope">
                    <el-tag :type="scope.row.isCheat ? 'danger' : 'success'">
                        {{ scope.row.isCheat ? '是' : '否' }}
                    </el-tag>
                </template>
            </el-table-column>
            <el-table-column label="舞弊原因" align="center" prop="cheatReason" min-width="180" show-overflow-tooltip/>
            <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="120">
                <template #default="scope">
                    <el-button
                            link
                            type="primary"
                            icon="View"
                            @click="handleDetail(scope.row)"
                            v-hasPermi="['exam:cheatRecord:query']"
                    >详情
                    </el-button>
                    <el-button
                            link
                            type="danger"
                            icon="Delete"
                            @click="handleDelete(scope.row)"
                            v-hasPermi="['exam:cheatRecord:remove']"
                    >删除
                    </el-button>
                </template>
            </el-table-column>
        </el-table>

        <!-- 分页组件 -->
        <pagination
                v-show="total > 0"
                :total="total"
                v-model:page="queryParams.pageNum"
                v-model:limit="queryParams.pageSize"
                @pagination="getList"
        />

        <!-- 详情对话框 -->
        <vxe-modal :title="detailTitle" v-model="detailOpen" width="600px" show-maximize showFooter resize>
            <el-descriptions :column="2" border>
                <el-descriptions-item label="考试标题" :span="2">{{ detailData.examTitle || '-' }}</el-descriptions-item>
                <el-descriptions-item label="用户名">{{ detailData.userName || '-' }}</el-descriptions-item>
                <el-descriptions-item label="状态">
                    <dict-tag v-if="detailData.status" :options="exam_status" :value="detailData.status"/>
                    <span v-else>-</span>
                </el-descriptions-item>
                <el-descriptions-item label="开始时间">
                    {{ detailData.startTime ? parseTime(detailData.startTime) : '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="交卷时间">
                    {{ detailData.submitTime ? parseTime(detailData.submitTime) : '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="考试耗时">
                    {{ detailData.durationSeconds ? formatDuration(detailData.durationSeconds) : '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="离开页面次数">{{ detailData.leaveCount ?? 0 }} 次</el-descriptions-item>
                <el-descriptions-item label="是否超时">
                    <el-tag :type="detailData.isTimeout ? 'danger' : 'success'">
                        {{ detailData.isTimeout ? '是' : '否' }}
                    </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="是否舞弊">
                    <el-tag :type="detailData.isCheat ? 'danger' : 'success'">
                        {{ detailData.isCheat ? '是' : '否' }}
                    </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="舞弊原因" :span="2">{{ detailData.cheatReason || '-' }}</el-descriptions-item>
            </el-descriptions>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" @click="detailOpen = false">关 闭</el-button>
                </div>
            </template>
        </vxe-modal>
    </div>
</template>

<script setup name="CheatRecord">
import {listCheatRecord, delCheatRecord} from "@/api/exam/cheatRecord"
import {parseTime} from "@/utils/huacai"

const {proxy} = getCurrentInstance()
const {exam_status} = proxy.useDict('exam_status')

const cheatRecordList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const total = ref(0)
const detailOpen = ref(false)
const detailTitle = ref('')
const detailData = ref({})

const data = reactive({
    queryParams: {
        pageNum: 1,
        pageSize: 10,
        examTitle: null,
        userName: null,
        isCheat: null,
        isTimeout: null,
        status: null
    }
})

const {queryParams} = toRefs(data)

/** 自定义序号 */
const indexMethod = (index) => {
    const pageNum = queryParams.value.pageNum - 1
    return (index + 1) + (pageNum * queryParams.value.pageSize)
}

/** 格式化耗时 */
const formatDuration = (seconds) => {
    if (!seconds) return '-'
    const h = Math.floor(seconds / 3600)
    const m = Math.floor((seconds % 3600) / 60)
    const s = seconds % 60
    if (h > 0) {
        return `${h}小时${m}分${s}秒`
    } else if (m > 0) {
        return `${m}分${s}秒`
    }
    return `${s}秒`
}

/** 查询作弊记录列表 */
const getList = () => {
    loading.value = true
    listCheatRecord(queryParams.value).then(response => {
        cheatRecordList.value = response.rows
        total.value = response.total
        loading.value = false
    })
}

/** 搜索按钮操作 */
const handleQuery = () => {
    queryParams.value.pageNum = 1
    getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
    proxy.resetForm("queryRef")
    handleQuery()
}

/** 多选框选中数据 */
const handleSelectionChange = (selection) => {
    ids.value = selection.map(item => item.euId)
}

/** 详情按钮操作 */
const handleDetail = (row) => {
    detailData.value = row
    detailTitle.value = '作弊记录详情'
    detailOpen.value = true
}

/** 删除按钮操作 */
const handleDelete = (row) => {
    const _euIds = row.euId || ids.value
    proxy.$modal.confirm('是否确认删除选中的作弊记录？').then(function () {
        return delCheatRecord(_euIds)
    }).then(() => {
        getList()
        proxy.$modal.msgSuccess("删除成功")
    }).catch(() => {
    })
}

/** 导出按钮操作 */
const handleExport = () => {
    proxy.download('exam/cheatRecord/export', {
        ...queryParams.value
    }, `cheat_record_${new Date().getTime()}.xlsx`)
}

getList()
</script>
