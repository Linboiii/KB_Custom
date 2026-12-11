// Extra fields our middleware puts on the request.
import "express-serve-static-core";

export interface AuthUser {
  id: number;
  name: string;
  email: string;
  createdAt: Date;
}

declare module "express-serve-static-core" {
  interface Request {
    /** Set by middleware/auth.ts after the JWT is checked. */
    user?: AuthUser;
    /** Set by validate(schema, "params"). */
    validatedParams?: any;
    /** Set by validate(schema, "query"). */
    validatedQuery?: any;
  }
}
