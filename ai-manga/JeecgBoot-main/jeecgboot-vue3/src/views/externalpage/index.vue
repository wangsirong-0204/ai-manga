<template>
  <div class="p-4">
    <!-- 汇总卡片 -->
    <a-row :gutter="16" class="mb-4">
      <a-col :span="6">
        <a-card :loading="loading" :bordered="false" hoverable>
          <div class="summary-card">
            <span class="summary-label">总浏览量</span>
            <p class="summary-value" :style="{ color: '#1890ff' }">{{ summaryData.totalViewCount }}</p>
          </div>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :loading="loading" :bordered="false" hoverable>
          <div class="summary-card">
            <span class="summary-label">总营收</span>
            <p class="summary-value" :style="{ color: '#52c41a' }">¥{{ formatMoney(summaryData.totalRevenue) }}</p>
          </div>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :loading="loading" :bordered="false" hoverable>
          <div class="summary-card">
            <span class="summary-label">今日浏览量</span>
            <p class="summary-value" :style="{ color: '#faad14' }">{{ summaryData.todayViewCount }}</p>
          </div>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card :loading="loading" :bordered="false" hoverable>
          <div class="summary-card">
            <span class="summary-label">今日营收</span>
            <p class="summary-value" :style="{ color: '#ff4d4f' }">¥{{ formatMoney(summaryData.todayRevenue) }}</p>
          </div>
        </a-card>
      </a-col>
    </a-row>

    <!-- 趋势图表 -->
    <a-card :loading="loading" :bordered="false" class="mb-4" title="趋势统计">
      <template #extra>
        <a-space>
          <a-range-picker
            v-model:value="dateRange"
            :placeholder="['开始日期', '结束日期']"
            @change="handleDateChange"
          />
        </a-space>
      </template>
      <div ref="chartRef" style="height: 380px; width: 100%"></div>
    </a-card>

    <!-- 每日明细表格 -->
    <a-card :loading="loading" :bordered="false" title="每日明细">
      <BasicTable @register="registerTable" />
    </a-card>
  </div>
</template>

<script lang="ts" setup>
  import { ref, reactive, onMounted, watch, nextTick } from 'vue';
  import { BasicTable, useTable } from '/@/components/Table';
  import { useECharts } from '/@/hooks/web/useECharts';
  import { useRootSetting } from '/@/hooks/setting/useRootSetting';
  import { columns, searchFormSchema } from './externalpage.data';
  import { getPageStatsList, getSummary, getTrend } from './externalpage.api';

  const loading = ref(true);
  const chartRef = ref<HTMLDivElement | null>(null);
  const dateRange = ref<[]>([]);
  const { setOptions } = useECharts(chartRef as Ref<HTMLDivElement>);
  const { getThemeColor } = useRootSetting();

  const summaryData = reactive({
    totalViewCount: 0,
    totalRevenue: 0,
    todayViewCount: 0,
    todayRevenue: 0,
  });

  const [registerTable, { reload }] = useTable({
    api: getPageStatsList,
    columns,
    formConfig: {
      schemas: searchFormSchema,
      autoAdvancedCol: 2,
    },
    striped: true,
    useSearchForm: true,
    showTableSetting: true,
    bordered: true,
    showIndexColumn: false,
    canResize: false,
    rowKey: 'id',
    pagination: true,
    actionColumn: null,
  });

  onMounted(() => {
    refreshData();
  });

  watch(
    () => getThemeColor.value,
    () => {
      nextTick(() => refreshChart());
    }
  );

  async function refreshData() {
    loading.value = true;
    try {
      // 并行请求汇总和趋势数据
      const [summaryRes, trendRes] = await Promise.all([
        getSummary(null),
        getTrend(getTrendParams()),
      ]);

      if (summaryRes.success) {
        Object.assign(summaryData, summaryRes.result);
      }

      if (trendRes.success) {
        buildChart(trendRes.result);
      }
    } finally {
      loading.value = false;
    }
  }

  function getTrendParams() {
    const params: Record<string, string> = {};
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0].format('YYYY-MM-DD');
      params.endDate = dateRange.value[1].format('YYYY-MM-DD');
    }
    return params;
  }

  function handleDateChange() {
    refreshChart();
  }

  async function refreshChart() {
    const trendRes = await getTrend(getTrendParams());
    if (trendRes.success) {
      buildChart(trendRes.result);
    }
  }

  function buildChart(data: any[]) {
    if (!data || data.length === 0) {
      setOptions({
        xAxis: { type: 'category', data: [] },
        yAxis: [{ type: 'value', name: '浏览量' }, { type: 'value', name: '营收' }],
        series: [],
        tooltip: { trigger: 'axis' },
      });
      return;
    }

    const xData = data.map((item) => item.type);
    const viewData = data.map((item) => Number(item.viewCount));
    const revenueData = data.map((item) => Number(item.revenue));

    setOptions({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'cross' },
      },
      legend: {
        data: ['浏览量', '营收'],
        top: 'bottom',
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '15%',
        containLabel: true,
      },
      xAxis: {
        type: 'category',
        data: xData,
        boundaryGap: true,
      },
      yAxis: [
        {
          type: 'value',
          name: '浏览量',
          min: 0,
        },
        {
          type: 'value',
          name: '营收 (元)',
          min: 0,
        },
      ],
      series: [
        {
          name: '浏览量',
          type: 'bar',
          data: viewData,
          itemStyle: {
            color: getThemeColor.value || '#1890ff',
            borderRadius: [4, 4, 0, 0],
          },
        },
        {
          name: '营收',
          type: 'line',
          yAxisIndex: 1,
          data: revenueData,
          smooth: true,
          itemStyle: {
            color: '#52c41a',
          },
        },
      ],
    });
  }

  function formatMoney(val: number | string): string {
    const num = Number(val) || 0;
    return num.toFixed(2);
  }
</script>

<style lang="less" scoped>
  .summary-card {
    text-align: center;
    padding: 8px 0;

    .summary-label {
      display: block;
      font-size: 14px;
      color: rgba(0, 0, 0, 0.45);
      line-height: 22px;
      margin-bottom: 8px;
    }

    .summary-value {
      font-size: 28px;
      font-weight: 600;
      line-height: 36px;
      margin: 0;
    }
  }

  .mb-4 {
    margin-bottom: 16px;
  }
</style>
