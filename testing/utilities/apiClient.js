const axios = require('axios');
const env = require('../config/env');

function createClient(token = null) {
  const instance = axios.create({
    baseURL: env.apiBaseUrl,
    timeout: env.timeout,
    validateStatus: () => true,
  });
  if (token) {
    instance.defaults.headers.common.Authorization = `Bearer ${token}`;
  }
  return instance;
}

async function request(method, url, { data = undefined, params = undefined, token = null, headers = {} } = {}) {
  const start = Date.now();
  const res = await axios({
    method,
    url: `${env.apiBaseUrl}${url.startsWith('/') ? url : `/${url}`}`,
    data,
    params,
    timeout: env.timeout,
    validateStatus: () => true,
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
  });
  return {
    status: res.status,
    data: res.data,
    headers: res.headers,
    elapsedMs: Date.now() - start,
  };
}

module.exports = {
  createClient,
  request,
};
