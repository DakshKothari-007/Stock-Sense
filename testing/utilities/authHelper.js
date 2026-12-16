function extractToken(res) {
  return res?.data?.token || res?.data?.data?.token || null;
}

module.exports = { extractToken };
