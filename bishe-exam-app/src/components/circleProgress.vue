<template>
    <view class="circle-progress">
        <canvas :canvas-id="'cp-' + uid" :id="'cp-' + uid" class="progress-canvas"></canvas>
        <view class="progress-center">
            <text class="progress-text">{{ percent }}%</text>
        </view>
    </view>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue';

const props = defineProps({
    percent: { type: Number, default: 0 },
    color: { type: String, default: '#ffffff' },
    bgColor: { type: String, default: 'rgba(255,255,255,0.3)' },
    size: { type: Number, default: 70 },
    lineWidth: { type: Number, default: 6 }
});

const uid = ref(Math.random().toString(36).slice(2, 8));

const draw = () => {
    const canvasId = 'cp-' + uid.value;
    const ctx = uni.createCanvasContext(canvasId);
    const dpr = uni.getSystemInfoSync().pixelRatio || 2;
    const size = props.size;
    const lw = props.lineWidth;
    const r = (size - lw) / 2;

    ctx.clearRect(0, 0, size, size);

    // background arc
    ctx.beginPath();
    ctx.arc(size / 2, size / 2, r, 0, 2 * Math.PI);
    ctx.setStrokeStyle(props.bgColor);
    ctx.setLineWidth(lw);
    ctx.stroke();

    // progress arc
    const angle = (props.percent / 100) * 2 * Math.PI;
    ctx.beginPath();
    ctx.arc(size / 2, size / 2, r, -Math.PI / 2, -Math.PI / 2 + angle);
    ctx.setStrokeStyle(props.color);
    ctx.setLineWidth(lw);
    ctx.setLineCap('round');
    ctx.stroke();

    ctx.draw();
};

onMounted(() => {
    setTimeout(draw, 100);
});

watch(() => props.percent, () => {
    setTimeout(draw, 50);
});
</script>

<style scoped>
.circle-progress {
    position: relative;
    width: 70px;
    height: 70px;
}
.progress-canvas {
    width: 70px;
    height: 70px;
}
.progress-center {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    text-align: center;
}
.progress-text {
    font-size: 13px;
    font-weight: 700;
    color: #ffffff;
}
</style>
