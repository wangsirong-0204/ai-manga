import { defHttp } from '/@/utils/http/axios';

enum Api {
  list = '/pageStats/list',
  summary = '/pageStats/summary',
  trend = '/pageStats/trend',
  exportXls = '/pageStats/exportXls',
}

export const getExportUrl = Api.exportXls;

/**
 * 查询分页列表
 */
export const getPageStatsList = (params) => {
  return defHttp.get({ url: Api.list, params });
};

/**
 * 获取汇总数据
 */
export const getSummary = (params?) => {
  return defHttp.get({ url: Api.summary, params });
};

/**
 * 获取趋势数据
 */
export const getTrend = (params) => {
  return defHttp.get({ url: Api.trend, params });
};
