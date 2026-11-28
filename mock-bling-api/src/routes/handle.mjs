// Leva as exceções síncronas do handler ao tratador central do app.

export function handle(handler) {
  return (request, response, next) => {
    try {
      handler(request, response);
    } catch (error) {
      next(error);
    }
  };
}
