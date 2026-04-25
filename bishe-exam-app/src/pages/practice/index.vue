<template>
    <view class="practice-container">
        <!-- 加载中 -->
        <view class="state-view" v-if="loading">
            <text class="state-text">正在加载...</text>
        </view>
        <!-- 无分类 -->
        <view class="state-view" v-else-if="categoryList.length === 0">
            <text class="state-text">暂无分类</text>
        </view>
        <!-- 内容区域 -->
        <view class="practice-content" v-else>
            <view class="category-list">
                <view class="category-item" v-for="(category, index) in categoryList"
                      :key="category.categoryId" @click="goToQuestions(category.categoryId)">
                    <view class="color-dot" :style="{ backgroundColor: getCategoryColor(index)}"/>
                    <view class="category-info">
                        <text class="category-name">{{ category.name }}</text>
                    </view>
                </view>
            </view>
        </view>
    </view>
</template>

<script setup>
import {onMounted, ref} from 'vue'
import {selectAllCategoryList} from "@/pages/api/exam/category";

const categoryList = ref([])
const loading = ref(true)

const getCategoryColor = (index) => {
    const hue = (index * 137.508) % 360
    return `hsl(${hue}, 70%, 60%)`
}

const goToQuestions = (categoryId) => {
    uni.navigateTo({
        url: '/pages/practice/questions?id=' + categoryId
    })
}

onMounted(() => {
    selectAllCategoryList().then(res => {
        categoryList.value = Array.isArray(res && res.data) ? res.data : []
        loading.value = false
    }).catch(() => {
        loading.value = false
    })
})
</script>

<style lang="scss">
page {
    background-color: #f8f9fa;
}

.practice-container {
    padding-top: 20px;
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

.practice-content {
    padding: 20px;

    .category-list {
        display: flex;
        flex-direction: column;
        gap: 15px;

        .category-item {
            background: white;
            border-radius: 15px;
            padding: 15px;
            box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
            display: flex;
            align-items: center;

            .color-dot {
                width: 20px;
                height: 20px;
                border-radius: 50%;
                margin-right: 15px;
                flex-shrink: 0;
            }

            .category-info {
                flex: 1;

                .category-name {
                    font-size: 16px;
                    font-weight: 500;
                    color: #333;
                }
            }
        }
    }
}
</style>
