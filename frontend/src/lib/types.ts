// Tipos de la API (apps/api/app/schemas). Mantener en sincronía con docs/areas/backend.md

export type Unit = "kg" | "unidad" | "docena" | "ciento" | "atado" | "jaba" | "saco" | "arroba";

export type Category = { id: number; name: string; slug: string; icon: string };

export type BaseProduct = {
  id: number;
  name: string;
  slug: string;
  category: string;
  photo_url: string | null;
  default_unit: Unit;
};

export type Rating = { average: number | null; count: number };

export type FarmRef = {
  slug: string;
  name: string;
  district: string;
  verified: boolean;
  rating: Rating;
  distance_km: number;
};

export type Product = {
  id: number;
  name: string;
  base: string;
  category: string;
  variety: string | null;
  description: string;
  image: string | null;
  price: number;
  unit: Unit;
  unit_kg: number | null;
  price_per_kg: number | null;
  min_qty: number;
  step: number;
  stock: number;
  farm: FarmRef | null;
};

export type MyProduct = Product & { is_active: boolean; hidden: boolean; photo_url: string | null };

export type FarmCard = {
  slug: string;
  name: string;
  owner_name: string;
  district: string;
  cover_url: string | null;
  photo_url: string | null;
  verified: boolean;
  rating: Rating;
  distance_km: number;
  products: string[];
  offers_pickup: boolean;
  offers_delivery: boolean;
  offers_meetup: boolean;
};

export type Review = { id: number; author: string; stars: number; comment: string; created_at: string };

export type FarmDetail = FarmCard & {
  description: string;
  min_order: number | null;
  delivery_fee: number;
  delivery_radius_km: number;
  meetup_place: string | null;
  meetup_day: string | null;
  member_since: string;
  product_list: Product[];
  reviews: Review[];
};

export type MyFarm = {
  id: number;
  slug: string;
  name: string;
  description: string;
  photo_url: string | null;
  cover_url: string | null;
  district: string;
  lat: number;
  lng: number;
  verified: boolean;
  hidden: boolean;
  min_order: number | null;
  offers_pickup: boolean;
  offers_delivery: boolean;
  delivery_fee: number;
  delivery_radius_km: number;
  offers_meetup: boolean;
  meetup_place: string | null;
  meetup_day: string | null;
};

export type OrderStatus = "pending" | "confirmed" | "ready" | "delivered" | "cancelled";
export type CancelReason = "rejected" | "buyer" | "farmer" | "expired" | "no_show";
export type DeliveryType = "pickup" | "delivery" | "meetup";
export type OrderAction = "confirm" | "reject" | "ready" | "deliver" | "no-show" | "farmer-cancel" | "cancel";

export type Reputation = { average: number | null; count: number; delivered: number; no_shows: number };

export type Order = {
  id: number;
  status: OrderStatus;
  cancel_reason: CancelReason | null;
  delivery_type: DeliveryType;
  address: string | null;
  desired_date: string | null;
  note: string;
  subtotal: number;
  delivery_fee: number;
  total: number;
  created_at: string;
  expires_at: string;
  delivered_at: string | null;
  my_role: "buyer" | "farmer";
  actions: OrderAction[];
  farm: {
    slug: string;
    name: string;
    district: string;
    cover_url: string | null;
    phone: string | null;
    pickup_lat: number | null;
    pickup_lng: number | null;
    meetup_place: string | null;
    meetup_day: string | null;
  };
  buyer: { name: string; phone: string | null; reputation: Reputation | null };
  items: { id: number; product_id: number; name: string; unit: Unit; image: string | null; unit_price: number; quantity: number; subtotal: number }[];
  events: { status: OrderStatus; by: "buyer" | "farmer" | "system"; note: string; at: string }[];
  my_review: { stars: number; comment: string; published: boolean } | null;
  their_review: { stars: number; comment: string; published: boolean } | null;
  can_review: boolean;
  disputes: Dispute[];
};

/** Reclamo sobre un pedido; lo revisa el administrador. */
export type Dispute = { id: number; reason: string; status: "open" | "resolved"; resolution: string | null; created_at: string };

export type Summary = {
  sales_month: number;
  orders_month: number;
  pending: number;
  active: number;
  rating_average: number | null;
  rating_count: number;
  products_active: number;
  products_paused: number;
};
