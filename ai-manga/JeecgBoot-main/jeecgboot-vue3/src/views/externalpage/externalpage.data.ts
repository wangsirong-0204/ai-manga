import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';

export const columns: BasicColumn[] = [
  {
    title: '页面名称',
    dataIndex: 'pageName',
    width: 150,
    resizable: true,
  },
  {
    title: '页面URL',
    dataIndex: 'pageUrl',
    width: 300,
    resizable: true,
    ellipsis: true,
  },
  {
    title: '浏览量',
    dataIndex: 'viewCount',
    width: 100,
    resizable: true,
    sorter: true,
  },
  {
    title: '营收金额',
    dataIndex: 'revenue',
    width: 120,
    resizable: true,
    sorter: true,
    customRender: ({ text }) => {
      return text !== undefined && text !== null ? `¥${Number(text).toFixed(2)}` : '¥0.00';
    },
  },
  {
    title: '记录日期',
    dataIndex: 'recordDate',
    width: 120,
    resizable: true,
    sorter: true,
  },
  {
    title: '创建时间',
    dataIndex: 'createTime',
    width: 160,
    resizable: true,
  },
];

export const searchFormSchema: FormSchema[] = [
  {
    field: 'pageName',
    label: '页面名称',
    component: 'Input',
    colProps: { span: 8 },
  },
  {
    field: 'recordDate',
    label: '记录日期',
    component: 'RangePicker',
    componentProps: {
      valueType: 'Date',
    },
    colProps: { span: 8 },
  },
];
