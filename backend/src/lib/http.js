/** Error with an HTTP status, thrown from controllers and turned into JSON by errorHandler. */
class HttpError extends Error {
  constructor(status, message, errors) {
    super(message);
    this.status = status;
    this.errors = errors;
  }
}

/** Consistent success envelope: { success: true, message, data }. */
function ok(res, status, message, data) {
  return res.status(status).json({ success: true, message, data });
}

module.exports = { HttpError, ok };
