import { Router } from "express";
import validate from "../middleware/validate";
import authMiddleware from "../middleware/auth";
import { addToCartSchema, updateCartSchema, cartItemIdParamSchema } from "../schemas/cart.schema";
import {
  getCart,
  addToCart,
  updateCartItem,
  removeCartItem,
  checkout,
} from "../controllers/cart.controller";

const router = Router();

// Every cart route needs a logged-in user.
router.use(authMiddleware);

router.get("/", getCart);
router.post("/", validate(addToCartSchema), addToCart);
// /checkout must come before /:itemId routes
router.post("/checkout", checkout);
router.patch("/:itemId", validate(cartItemIdParamSchema, "params"), validate(updateCartSchema), updateCartItem);
router.delete("/:itemId", validate(cartItemIdParamSchema, "params"), removeCartItem);

export default router;
