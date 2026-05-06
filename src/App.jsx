import { useEffect, useRef, useState } from "react";
import keycloak, { initKeycloak } from "./keycloak";
import n11Logo from "./assets/images/logo.png";
import n11Icon from "./assets/icons/icon.png";
import electronicIcon from "./assets/icons/electronic.avif";
import fashionIcon from "./assets/icons/fashion.webp";
import homeIcon from "./assets/icons/home.avif";
import babyIcon from "./assets/icons/baby.webp";
import cosmeticIcon from "./assets/icons/cosmetic.avif";
import sportIcon from "./assets/icons/sport.webp";
import marketIcon from "./assets/icons/watch.webp";
import bookIcon from "./assets/icons/book.avif";

const categories = [
  { label: "Elektronik", icon: electronicIcon },
  { label: "Moda", icon: fashionIcon },
  { label: "Ev & Yaşam", icon: homeIcon },
  { label: "Anne & Bebek", icon: babyIcon },
  { label: "Kozmetik", icon: cosmeticIcon },
  { label: "Spor & Outdoor", icon: sportIcon },
  { label: "Süpermarket", icon: marketIcon },
  { label: "Kitap", icon: bookIcon },
];

const getInitialRoute = () => {
  if (window.location.hash.startsWith("#urun/")) {
    return { page: "detail", id: window.location.hash.replace("#urun/", "") };
  }
  if (window.location.hash === "#sepetim") return { page: "cart", id: null };
  if (window.location.hash === "#odeme") return { page: "checkout", id: null };
  if (window.location.hash === "#odeme-basarili") return { page: "payment-success", id: null };
  if (window.location.hash === "#odeme-basarisiz") return { page: "payment-failed", id: null };
  if (window.location.hash === "#urun-ekle") return { page: "create", id: null };
  return { page: "list", id: null };
};

const parsePrice = (price) => {
  if (typeof price === "number") {
    return Number.isFinite(price) ? price : 0;
  }

  const raw = String(price ?? "").trim();
  if (!raw) return 0;

  // Para birimi, boşluk vb. karakterleri temizle
  let cleaned = raw.replace(/[^\d.,-]/g, "");

  // Hem nokta hem virgül varsa: son görüleni ondalık kabul et
  const lastComma = cleaned.lastIndexOf(",");
  const lastDot = cleaned.lastIndexOf(".");

  if (lastComma > -1 && lastDot > -1) {
    if (lastComma > lastDot) {
      // 1.234,56 -> 1234.56
      cleaned = cleaned.replace(/\./g, "").replace(",", ".");
    } else {
      // 1,234.56 -> 1234.56
      cleaned = cleaned.replace(/,/g, "");
    }
  } else if (lastComma > -1) {
    // 1234,56 veya 1.234,56
    cleaned = cleaned.replace(/\./g, "").replace(",", ".");
  } else {
    // 1234.56 veya 1,234
    cleaned = cleaned.replace(/,/g, "");
  }

  const value = Number(cleaned);
  return Number.isFinite(value) ? value : 0;
};

const getCartItemKey = (item) => {
  const productId = item?.productId ?? item?.id;
  if (productId !== undefined && productId !== null) return `id:${productId}`;
  const name = item?.productNameSnapshot || item?.name || "urun";
  const price = item?.productPriceSnapshot ?? item?.price ?? 0;
  return `fallback:${name}-${price}`;
};

const formatPrice = (price) => {
  const numeric = parsePrice(price);
  return numeric.toLocaleString("tr-TR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }) + " TL";
};

const getLocalCartCountMap = () => {
  try {
    const raw = localStorage.getItem("cart_items");
    const parsed = JSON.parse(raw || "[]");
    if (!Array.isArray(parsed)) return {};

    return parsed.reduce((acc, item) => {
      const key = getCartItemKey(item);
      acc[key] = (acc[key] || 0) + 1;
      return acc;
    }, {});
  } catch {
    return {};
  }
};

const getUniqueProductCount = (items) => {
  const uniqueIds = new Set(
    (Array.isArray(items) ? items : [])
      .map((item) => item?.productId ?? item?.id)
      .filter((id) => id !== undefined && id !== null)
      .map((id) => String(id))
  );

  return uniqueIds.size;
};

function App() {
  const PRODUCT_PAGE_SIZE = 15;
  const [authState, setAuthState] = useState({
    initialized: false,
    authenticated: false,
    userName: "",
  });
  const [authError, setAuthError] = useState("");
  const [profileSyncError, setProfileSyncError] = useState("");
  const [route, setRoute] = useState(getInitialRoute);
  const [products, setProducts] = useState([]);
  const [productsLoading, setProductsLoading] = useState(false);
  const [productsError, setProductsError] = useState("");
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState("");
  const [createForm, setCreateForm] = useState({
    name: "",
    description: "",
    price: "",
    stock: "",
  });
  const [createImageFile, setCreateImageFile] = useState(null);
  const [createLoading, setCreateLoading] = useState(false);
  const [createFeedback, setCreateFeedback] = useState({ type: "", message: "" });
  const [cartCount, setCartCount] = useState(0);
  const [cartItems, setCartItems] = useState([]);
  const [toast, setToast] = useState({ message: "", type: "warning" });
  const [currentProductPage, setCurrentProductPage] = useState(1);
  const [checkoutLoading, setCheckoutLoading] = useState(false);
  const [checkoutError, setCheckoutError] = useState("");
  const [checkoutOrder, setCheckoutOrder] = useState(null);
  const [checkoutAgreement, setCheckoutAgreement] = useState(false);
  const [selectedInstallment, setSelectedInstallment] = useState(1);
  const [paymentLoading, setPaymentLoading] = useState(false);
  const [paymentError, setPaymentError] = useState("");
  const [paymentFailureMessage, setPaymentFailureMessage] = useState("");
  const [paymentStatusView, setPaymentStatusView] = useState({ status: "", message: "" });
  const [paymentPollingOrderId, setPaymentPollingOrderId] = useState("");
  const paymentPollingRef = useRef(null);
  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
  const CART_API_BASE_URL = API_BASE_URL;

  const getAuthHeaders = async (isMultipart = false) => {
    const headers = isMultipart ? {} : { "Content-Type": "application/json" };
    if (authState.authenticated) {
      await keycloak.updateToken(30);
      headers.Authorization = `Bearer ${keycloak.token}`;
    }
    return headers;
  };

  const getProductImageUrl = (product) => {
    const imageValue =
      product?.imageFileName ||
      product?.imagePath ||
      product?.imageUrl ||
      product?.imageName ||
      product?.image ||
      product?.photo ||
      product?.photoName;

    if (!imageValue) return "";

    const normalized = String(imageValue).trim();
    if (!normalized) return "";

    if (/^https?:\/\//i.test(normalized)) {
      return normalized;
    }

    if (normalized.startsWith("/api/")) {
      return `${API_BASE_URL}${normalized}`;
    }

    if (normalized.startsWith("/")) {
      return `${API_BASE_URL}${normalized}`;
    }

    return `${API_BASE_URL}/api/v1/products/images/${encodeURIComponent(normalized)}`;
  };

  useEffect(() => {
    let favicon = document.querySelector("link[rel='icon']");
    if (!favicon) {
      favicon = document.createElement("link");
      favicon.setAttribute("rel", "icon");
      document.head.appendChild(favicon);
    }
    favicon.setAttribute("type", "image/png");
    favicon.setAttribute("href", n11Icon);

    let isMounted = true;

    const initAuth = async () => {
      try {
        const authenticated = await initKeycloak({
          onLoad: "check-sso",
          pkceMethod: "S256",
          checkLoginIframe: false,
        });

        let userName = "";
        if (authenticated) {
          await keycloak.updateToken(30);

          const endpoint = `${API_BASE_URL}/api/v1/users/me`;
          const syncResponse = await fetch(endpoint, {
            method: "GET",
            headers: {
              Authorization: `Bearer ${keycloak.token}`,
            },
          });

          if (!syncResponse.ok) {
            const rawError = await syncResponse.text();
            let errorMessage = `Profil sync başarısız (${syncResponse.status}) - ${endpoint}`;
            if (rawError) {
              errorMessage += `: ${rawError}`;
            }
            throw new Error(errorMessage);
          }

          const profile = await keycloak.loadUserProfile();
          userName = profile.firstName || profile.username || profile.email || "Kullanıcı";
        }

        if (isMounted) {
          setAuthState({ initialized: true, authenticated, userName });
        }
      } catch (error) {
        if (isMounted) {
          setAuthState({ initialized: true, authenticated: false, userName: "" });
          const message = error?.message || "Oturum kontrolünde hata oluştu.";
          setAuthError(message);
          setProfileSyncError(message);
        }
      }
    };

    initAuth();
    return () => {
      isMounted = false;
    };
  }, []);

  useEffect(() => {
    if (!toast.message) return;
    const timer = setTimeout(() => setToast({ message: "", type: "warning" }), 2500);
    return () => clearTimeout(timer);
  }, [toast.message]);

  const loadGuestCartFromLocalStorage = () => {
    const rawCart = localStorage.getItem("cart_items");
    if (!rawCart) {
      setCartItems([]);
      setCartCount(0);
      return;
    }

    try {
      const parsed = JSON.parse(rawCart);
      if (Array.isArray(parsed)) {
        setCartItems(parsed);
        setCartCount(getUniqueProductCount(parsed));
      } else {
        setCartItems([]);
        setCartCount(0);
      }
    } catch {
      setCartItems([]);
      setCartCount(0);
    }
  };

  const loadCartForAuthenticatedUser = async () => {
    try {
      await keycloak.updateToken(30);
      const userId = keycloak.tokenParsed?.sub || keycloak.subject;
      if (!userId) {
        loadGuestCartFromLocalStorage();
        return;
      }

      const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart`, {
        method: "GET",
        headers: {
          "user-id": String(userId),
          Authorization: `Bearer ${keycloak.token}`,
        },
      });

      if (!response.ok) {
        throw new Error("Sepet bilgisi alınamadı.");
      }

      const data = await response.json();
      const remoteItems = Array.isArray(data)
        ? data
        : Array.isArray(data?.items)
          ? data.items
          : Array.isArray(data?.cartItems)
            ? data.cartItems
            : [];

      setCartItems((prevItems) => {
        const prevOrderMap = new Map(
          (Array.isArray(prevItems) ? prevItems : []).map((item, index) => [
            String(item?.productId ?? item?.id ?? `idx-${index}`),
            index,
          ])
        );

        const sortedRemoteItems = [...remoteItems].sort((a, b) => {
          const aKey = String(a?.productId ?? a?.id ?? "");
          const bKey = String(b?.productId ?? b?.id ?? "");
          const aIndex = prevOrderMap.has(aKey) ? prevOrderMap.get(aKey) : Number.MAX_SAFE_INTEGER;
          const bIndex = prevOrderMap.has(bKey) ? prevOrderMap.get(bKey) : Number.MAX_SAFE_INTEGER;
          return aIndex - bIndex;
        });

        return sortedRemoteItems;
      });

      setCartCount(getUniqueProductCount(remoteItems));
    } catch {
      // Auth kullanıcıda endpoint hata verirse fallback: local sepet
      loadGuestCartFromLocalStorage();
    }
  };

  useEffect(() => {
    if (!authState.initialized) return;

    if (authState.authenticated) {
      loadCartForAuthenticatedUser();
    } else {
      loadGuestCartFromLocalStorage();
    }

    const onStorage = (event) => {
      if (event.key !== "cart_items") return;
      if (authState.authenticated) return;
      loadGuestCartFromLocalStorage();
    };

    window.addEventListener("storage", onStorage);
    return () => window.removeEventListener("storage", onStorage);
  }, [authState.initialized, authState.authenticated]);

  useEffect(() => {
    const onHashChange = () => setRoute(getInitialRoute());
    window.addEventListener("hashchange", onHashChange);
    return () => window.removeEventListener("hashchange", onHashChange);
  }, []);

  const goToList = () => {
    window.location.hash = "#urunler";
    setRoute({ page: "list", id: null });
    setCreateFeedback({ type: "", message: "" });
  };

  const goToCreate = () => {
    window.location.hash = "#urun-ekle";
    setRoute({ page: "create", id: null });
    setCreateFeedback({ type: "", message: "" });
  };

  const goToDetail = (id) => {
    window.location.hash = `#urun/${id}`;
    setRoute({ page: "detail", id: String(id) });
  };

  const goToCart = () => {
    window.location.hash = "#sepetim";
    setRoute({ page: "cart", id: null });

    if (authState.authenticated) {
      loadCartForAuthenticatedUser();
    } else {
      loadGuestCartFromLocalStorage();
    }
  };

  const goToCheckout = async () => {
    if (!authState.authenticated) {
      await keycloak.login({
        redirectUri: `${window.location.origin}${window.location.pathname}#odeme`,
      });
      return;
    }

    window.location.hash = "#odeme";
    setRoute({ page: "checkout", id: null });
  };

  const goToPaymentSuccess = () => {
    window.location.hash = "#odeme-basarili";
    setRoute({ page: "payment-success", id: null });
  };

  const goToPaymentFailed = () => {
    window.location.hash = "#odeme-basarisiz";
    setRoute({ page: "payment-failed", id: null });
  };

  const handleCompletePayment = async () => {
    if (!authState.authenticated) {
      await keycloak.login({
        redirectUri: `${window.location.origin}${window.location.pathname}#odeme`,
      });
      return;
    }

    setPaymentError("");
    setPaymentFailureMessage("");
    setPaymentStatusView({ status: "", message: "" });
    setPaymentLoading(true);

    try {
      if (authState.authenticated) {
        await keycloak.updateToken(30);
      }

      const headers = { "Content-Type": "application/json" };
      if (authState.authenticated) {
        headers.Authorization = `Bearer ${keycloak.token}`;
      }

      const orderId =
        checkoutOrder?.orderId ||
        checkoutOrder?.id ||
        checkoutOrder?.order?.id ||
        checkoutOrder?.data?.orderId ||
        checkoutOrder?.data?.id;

      if (!orderId) {
        throw new Error("Sipariş numarası bulunamadı. Lütfen sayfayı yenileyip tekrar deneyin.");
      }

      const response = await fetch(`${API_BASE_URL}/api/v1/orders/${encodeURIComponent(orderId)}/publish-payment-requested`, {
        method: "POST",
        headers,
      });

      const rawText = await response.text();
      let paymentData = null;
      try {
        paymentData = rawText ? JSON.parse(rawText) : null;
      } catch {
        paymentData = null;
      }

      if (!response.ok) {
        throw new Error(rawText || "Ödeme işlemi başarısız.");
      }

      setPaymentStatusView({
        status: "PAYMENT_PENDING",
        message: paymentData?.message || "Ödeme isteği alındı. Durum kontrol ediliyor...",
      });
      setPaymentPollingOrderId(String(orderId));
    } catch (error) {
      setPaymentError(error?.message || "Ödeme işlemi başarısız.");
    } finally {
      setPaymentLoading(false);
    }
  };

  useEffect(() => {
    if (!paymentPollingOrderId || route.page !== "checkout") return;

    let cancelled = false;

    const stopPolling = () => {
      if (paymentPollingRef.current) {
        clearInterval(paymentPollingRef.current);
        paymentPollingRef.current = null;
      }
    };

    const fetchPaymentStatus = async () => {
      try {
        const headers = { "Content-Type": "application/json" };
        if (authState.authenticated) {
          await keycloak.updateToken(30);
          headers.Authorization = `Bearer ${keycloak.token}`;
        }

        const res = await fetch(
          `${API_BASE_URL}/api/v1/orders/${encodeURIComponent(paymentPollingOrderId)}/status`,
          {
            method: "GET",
            headers,
          }
        );

        const raw = await res.text();
        let data = null;
        try {
          data = raw ? JSON.parse(raw) : null;
        } catch {
          data = null;
        }

        if (!res.ok) {
          throw new Error(raw || "Ödeme durumu alınamadı.");
        }

        const status = String(data?.status || "").toUpperCase();
        const message =
          data?.message ||
          (status === "PAID"
            ? "Ödeme başarıyla tamamlandı."
            : status === "PAYMENT_FAILED"
              ? "Ödeme başarısız oldu."
              : "Ödeme bekleniyor...");

        if (!cancelled) {
          setPaymentStatusView({ status, message });
        }

        if (status === "PAID" || status === "PAYMENT_FAILED") {
          stopPolling();
          setPaymentPollingOrderId("");
        }
      } catch (error) {
        if (!cancelled) {
          setPaymentError(error?.message || "Ödeme durumu kontrol edilirken hata oluştu.");
        }
      }
    };

    fetchPaymentStatus();
    paymentPollingRef.current = setInterval(fetchPaymentStatus, 2000);

    return () => {
      cancelled = true;
      stopPolling();
    };
  }, [paymentPollingOrderId, route.page, authState.authenticated, API_BASE_URL]);

  const handleAddToCart = async (product) => {
    const productId = product?.id;
    const targetProduct = products.find((p) => String(p.id) === String(productId));
    const currentStock = Number(targetProduct?.stock ?? product?.stock ?? 0);

    if (!Number.isFinite(currentStock) || currentStock <= 0) {
      setToast({ message: "Bu üründen daha fazla ekleyemezsiniz!", type: "warning" });
      return;
    }

    if (authState.authenticated) {
      try {
        await keycloak.updateToken(30);
        const userId = keycloak.tokenParsed?.sub || keycloak.subject;
        if (!userId) throw new Error("Kullanıcı bilgisi alınamadı.");

        const payload = {
          productId: String(productId),
          quantity: "1",
        };

        const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart/items`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "user-id": String(userId),
            Authorization: `Bearer ${keycloak.token}`,
          },
          body: JSON.stringify(payload),
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Sepete ekleme başarısız.");
        }

        await loadCartForAuthenticatedUser();
        setToast({ message: "Ürün Sepete Eklendi", type: "success" });
      } catch (error) {
        setToast({ message: error?.message || "Sepete ekleme başarısız.", type: "warning" });
        return;
      }
    } else {
      const rawCart = localStorage.getItem("cart_items");
      let current = [];
      try {
        const parsed = JSON.parse(rawCart || "[]");
        current = Array.isArray(parsed) ? parsed : [];
      } catch {
        current = [];
      }

      const next = [...current, product];
      localStorage.setItem("cart_items", JSON.stringify(next));
      setCartItems(next);
      setCartCount(getUniqueProductCount(next));
      setToast({ message: "Ürün Sepete Eklendi", type: "success" });
    }

    setProducts((prev) =>
      prev.map((p) =>
        String(p.id) === String(productId)
          ? { ...p, stock: Math.max(0, Number(p.stock || 0) - 1) }
          : p
      )
    );

    setSelectedProduct((prev) => {
      if (!prev || String(prev.id) !== String(productId)) return prev;
      return { ...prev, stock: Math.max(0, Number(prev.stock || 0) - 1) };
    });
  };

  const handleCartQuantityChange = async (itemKey, delta) => {
    if (authState.authenticated) {
      const groupedMapForAuth = cartItems.reduce((acc, item) => {
        const key = getCartItemKey(item);
        if (!acc[key]) {
          acc[key] = { item, quantity: 0 };
        }
        acc[key].quantity += 1;
        return acc;
      }, {});

      const targetForAuth = groupedMapForAuth[itemKey];
      if (!targetForAuth) return;

      const productId = targetForAuth.item?.productId ?? targetForAuth.item?.id;
      if (!productId) return;

      if (delta > 0) {
        const targetProduct = products.find((p) => String(p.id) === String(productId));
        const currentStock = Number(targetProduct?.stock ?? 0);
        if (!Number.isFinite(currentStock) || currentStock <= 0) {
          setToast({ message: "Bu üründen daha fazla ekleyemezsiniz!", type: "warning" });
          return;
        }
      }

      try {
        await keycloak.updateToken(30);
        const userId = keycloak.tokenParsed?.sub || keycloak.subject;
        if (!userId) throw new Error("Kullanıcı bilgisi alınamadı.");

        const operation = delta > 0 ? "INCREASE" : "DECREASE";
        const response = await fetch(`${CART_API_BASE_URL}/api/v1/cart/items/${productId}/quantity`, {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            "user-id": String(userId),
            Authorization: `Bearer ${keycloak.token}`,
          },
          body: JSON.stringify({ operation, amount: 1 }),
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Sepet güncellenemedi.");
        }

        await loadCartForAuthenticatedUser();

        setProducts((prev) =>
          prev.map((p) =>
            String(p.id) === String(productId)
              ? {
                  ...p,
                  stock:
                    operation === "INCREASE"
                      ? Math.max(0, Number(p.stock || 0) - 1)
                      : Number(p.stock || 0) + 1,
                }
              : p
          )
        );

        setSelectedProduct((prev) => {
          if (!prev || String(prev.id) !== String(productId)) return prev;
          return {
            ...prev,
            stock:
              operation === "INCREASE"
                ? Math.max(0, Number(prev.stock || 0) - 1)
                : Number(prev.stock || 0) + 1,
          };
        });

        return;
      } catch (error) {
        setToast({ message: error?.message || "Sepet güncellenemedi.", type: "warning" });
        return;
      }
    }

    if (delta > 0) {
      const groupedMapForIncrease = cartItems.reduce((acc, item) => {
        const key = getCartItemKey(item);
        if (!acc[key]) {
          acc[key] = { item, quantity: 0 };
        }
        acc[key].quantity += 1;
        return acc;
      }, {});

      const targetForIncrease = groupedMapForIncrease[itemKey];
      if (!targetForIncrease) return;
      handleAddToCart(targetForIncrease.item);
      return;
    }

    const groupedMap = cartItems.reduce((acc, item) => {
      const key = getCartItemKey(item);
      if (!acc[key]) {
        acc[key] = { item, quantity: 0 };
      }
      acc[key].quantity += 1;
      return acc;
    }, {});

    const target = groupedMap[itemKey];
    if (!target) return;

    const nextQty = Math.max(0, target.quantity + delta);
    if (nextQty === target.quantity) return;
    target.quantity = nextQty;

    const nextFlat = Object.values(groupedMap).flatMap(({ item, quantity }) =>
      Array.from({ length: quantity }, () => item)
    );

    localStorage.setItem("cart_items", JSON.stringify(nextFlat));
    setCartItems(nextFlat);
    setCartCount(getUniqueProductCount(nextFlat));

    if (delta < 0 && target?.item?.id !== undefined && target?.item?.id !== null) {
      const productId = target.item.id;
      setProducts((prev) =>
        prev.map((p) =>
          String(p.id) === String(productId)
            ? { ...p, stock: Number(p.stock || 0) + Math.abs(delta) }
            : p
        )
      );

      setSelectedProduct((prev) => {
        if (!prev || String(prev.id) !== String(productId)) return prev;
        return { ...prev, stock: Number(prev.stock || 0) + Math.abs(delta) };
      });
    }
  };

  const fetchProducts = async () => {
    setProductsLoading(true);
    setProductsError("");
    try {
      const pageSize = 15;
      let page = 0;
      let hasMore = true;
      const allProducts = [];

      while (hasMore) {
        const headers = await getAuthHeaders();
        const params = new URLSearchParams({
          page: String(page),
          size: String(pageSize),
          pageNumber: String(page),
          pageSize: String(pageSize),
          limit: String(pageSize),
          offset: String(page * pageSize),
        });

        const response = await fetch(`${API_BASE_URL}/api/v1/products?${params.toString()}`, {
          method: "GET",
          headers,
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Ürünler alınamadı.");
        }

        const data = await response.json();
        const root = data?.data ?? data;
        const pageItems = Array.isArray(root)
          ? root
          : Array.isArray(root?.content)
            ? root.content
            : Array.isArray(root?.items)
              ? root.items
              : Array.isArray(root?.results)
                ? root.results
                : [];

        allProducts.push(...pageItems);

        const totalPages = Number(root?.totalPages ?? root?.pages);
        const currentPage = Number(
          root?.number ?? root?.page ?? root?.pageNumber ?? page
        );
        const isLast = Boolean(root?.last);
        const hasNextFlag = root?.hasNext;
        const nextPage = root?.nextPage;

        if (typeof hasNextFlag === "boolean") {
          hasMore = hasNextFlag;
        } else if (nextPage !== undefined && nextPage !== null) {
          hasMore = true;
          page = Number(nextPage);
        } else if (Number.isFinite(totalPages) && totalPages > 0) {
          hasMore = currentPage + 1 < totalPages;
        } else if (isLast) {
          hasMore = false;
        } else {
          hasMore = pageItems.length === pageSize;
        }

        if (hasMore && !(nextPage !== undefined && nextPage !== null)) {
          page += 1;
        }

        if (page > 200) {
          hasMore = false;
        }
      }

      const dedupedById = Array.from(
        new Map(allProducts.map((item, index) => [String(item?.id ?? `no-id-${index}`), item])).values()
      );

      // Sayfa yenilendiğinde sepetteki adetleri de dikkate alarak görünen stoğu düşür
      const cartCountMap = getLocalCartCountMap();
      const adjusted = dedupedById.map((product) => {
        const reservedQty = cartCountMap[getCartItemKey(product)] || 0;
        return {
          ...product,
          stock: Math.max(0, Number(product.stock || 0) - reservedQty),
        };
      });

      setProducts(adjusted);
      setCurrentProductPage(1);
    } catch (error) {
      setProductsError(error.message || "Ürünler yüklenirken hata oluştu.");
    } finally {
      setProductsLoading(false);
    }
  };

  const fetchProductDetail = async (id) => {
    if (!id) return;
    setDetailLoading(true);
    setDetailError("");
    setSelectedProduct(null);
    try {
      const headers = await getAuthHeaders();
      const response = await fetch(`${API_BASE_URL}/api/v1/products/${id}`, {
        method: "GET",
        headers,
      });

      if (!response.ok) {
        const raw = await response.text();
        throw new Error(raw || "Ürün detayı alınamadı.");
      }

      const data = await response.json();

      // Detay sayfasında da refresh sonrası görünen stok sepetle tutarlı olsun
      const cartCountMap = getLocalCartCountMap();
      const reservedQty = cartCountMap[getCartItemKey(data)] || 0;
      const adjustedDetail = {
        ...data,
        stock: Math.max(0, Number(data.stock || 0) - reservedQty),
      };

      setSelectedProduct(adjustedDetail);
    } catch (error) {
      setDetailError(error.message || "Ürün detayı yüklenirken hata oluştu.");
    } finally {
      setDetailLoading(false);
    }
  };

  useEffect(() => {
    if (route.page === "list") {
      fetchProducts();
    }
    if (route.page === "detail") {
      fetchProductDetail(route.id);
    }
  }, [route.page, route.id]);

  useEffect(() => {
    if (route.page !== "checkout") return;

    let isMounted = true;

    const fetchOrderForCheckout = async () => {
      setCheckoutLoading(true);
      setCheckoutError("");

      try {
        if (authState.authenticated) {
          await keycloak.updateToken(30);
        }

        const keycloakUserId =
          keycloak.tokenParsed?.sub ||
          keycloak.subject ||
          "64fac377-6314-4fae-8aaa-7dc337e92353";

        const headers = { "Content-Type": "application/json" };
        if (authState.authenticated) {
          headers.Authorization = `Bearer ${keycloak.token}`;
        }

        const response = await fetch(`${API_BASE_URL}/api/v1/orders`, {
          method: "POST",
          headers,
          body: JSON.stringify({ keycloakUserId }),
        });

        if (!response.ok) {
          const raw = await response.text();
          throw new Error(raw || "Sipariş bilgisi alınamadı.");
        }

        const data = await response.json();
        if (isMounted) {
          setCheckoutOrder(data);
        }
      } catch (error) {
        if (isMounted) {
          setCheckoutError(error?.message || "Sipariş bilgisi yüklenirken hata oluştu.");
          setCheckoutOrder(null);
        }
      } finally {
        if (isMounted) {
          setCheckoutLoading(false);
        }
      }
    };

    fetchOrderForCheckout();

    return () => {
      isMounted = false;
    };
  }, [route.page, authState.authenticated]);

  const handleLogout = async () => {
    await keycloak.logout({
      redirectUri: `${window.location.origin}${window.location.pathname}`,
    });
  };

  const handleLogin = async () => {
    await keycloak.login({
      redirectUri: `${window.location.origin}${window.location.pathname}`,
    });
  };

  const handleCreateChange = (e) => {
    const { name, value } = e.target;
    setCreateForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleCreateImageChange = (e) => {
    const file = e.target.files?.[0] || null;
    setCreateImageFile(file);
  };

  const handleCreateSubmit = async (e) => {
    e.preventDefault();
    setCreateFeedback({ type: "", message: "" });
    setCreateLoading(true);
    try {
      const headers = await getAuthHeaders(true);
      const formData = new FormData();
      formData.append(
        "request",
        new Blob([JSON.stringify(createForm)], { type: "application/json" })
      );
      if (createImageFile) {
        formData.append("image", createImageFile);
      }

      const response = await fetch(`${API_BASE_URL}/api/v1/products`, {
        method: "POST",
        headers,
        body: formData,
      });

      if (!response.ok) {
        if (response.status === 401) {
          throw new Error("Yetkisiz işlem!");
        }
        const raw = await response.text();
        throw new Error(raw || "Ürün ekleme başarısız.");
      }

      setCreateForm({ name: "", description: "", price: "", stock: "" });
      setCreateImageFile(null);
      setToast({ message: "Ürün Listeye Eklendi", type: "success" });
      goToList();
    } catch (error) {
      const errorMessage = error?.message || "Ürün eklenemedi.";
      const normalizedMessage =
        errorMessage === "Failed to fetch" || /401/.test(errorMessage)
          ? "Yetkisiz işlem!"
          : errorMessage;

      setCreateFeedback({ type: "error", message: normalizedMessage });
    } finally {
      setCreateLoading(false);
    }
  };

  const renderPageContent = () => {
    if (route.page === "create") {
      return (
        <section className="content-card">
          <div className="content-header">
            <h3>Yeni Ürün Ekle</h3>
            <button type="button" onClick={goToList}>
              Listeye Dön
            </button>
          </div>
          <form className="product-form" onSubmit={handleCreateSubmit}>
            <input name="name" className="input" placeholder="Ürün Adı" value={createForm.name} onChange={handleCreateChange} required />
            <textarea name="description" className="textarea" placeholder="Ürün Açıklaması" value={createForm.description} onChange={handleCreateChange} required />
            <div className="two-col">
              <input name="price" className="input" placeholder="Fiyat (örn: 8.499)" value={createForm.price} onChange={handleCreateChange} required />
              <input name="stock" className="input" placeholder="Stok" value={createForm.stock} onChange={handleCreateChange} required />
            </div>
            <div className="file-upload-field">
              <label htmlFor="product-image" className="file-upload-label">
                <span className="file-upload-button">Fotoğraf Seç</span>
                <span className="file-upload-text">
                  {createImageFile ? createImageFile.name : "Henüz dosya seçilmedi"}
                </span>
              </label>
              <input
                id="product-image"
                type="file"
                accept="image/*"
                className="file-upload-input"
                onChange={handleCreateImageChange}
              />
            </div>
            {createFeedback.message && <p className={`form-feedback ${createFeedback.type}`}>{createFeedback.message}</p>}
            <button type="submit" className="submit-btn" disabled={createLoading}>
              {createLoading ? "Kaydediliyor..." : "Ürünü Kaydet"}
            </button>
          </form>
        </section>
      );
    }

    if (route.page === "detail") {
      return (
        <section className="content-card">
          <div className="content-header">
            <button type="button" onClick={goToList}>
              Listeye Dön
            </button>
          </div>
          {detailLoading && <p>Detay yükleniyor...</p>}
          {detailError && <p className="form-feedback error">{detailError}</p>}
          {selectedProduct && (
            <div className="product-detail-layout">
              <div className="detail-image-wrap">
                <div className="detail-image-shell">
                  {getProductImageUrl(selectedProduct) ? (
                    <img src={getProductImageUrl(selectedProduct)} alt={selectedProduct.name} className="detail-image" />
                  ) : (
                    <div className="detail-image-fallback">Görsel Yok</div>
                  )}
                </div>
              </div>

              <div className="detail-info-card">
                <h4 className="detail-product-title">{selectedProduct.name}</h4>
                <p className="detail-price">{formatPrice(selectedProduct.price)}</p>

                <div className="detail-meta-grid">
                  <div className="detail-meta-item">
                    <span className="meta-label">Stok</span>
                    <strong className="meta-value">{selectedProduct.stock}</strong>
                  </div>
                  <div className="detail-meta-item">
                    <span className="meta-label">Durum</span>
                    <strong className="meta-value">
                      {Number(selectedProduct.stock) > 0 ? "Satışta" : "Tükendi"}
                    </strong>
                  </div>
                </div>

                <div className="detail-description-box">
                  <span className="meta-label">Ürün Açıklaması</span>
                  <p>{selectedProduct.description}</p>
                </div>
              </div>
            </div>
          )}
        </section>
      );
    }

    if (route.page === "cart") {
      const groupedCartItems = authState.authenticated
        ? cartItems.map((item) => ({
            key: getCartItemKey(item),
            item,
            quantity: Math.max(0, Number(item?.quantity ?? 0)),
          }))
        : Object.values(
            cartItems.reduce((acc, item) => {
              const key = getCartItemKey(item);
              if (!acc[key]) {
                acc[key] = { key, item, quantity: 0 };
              }
              acc[key].quantity += 1;
              return acc;
            }, {})
          );

      const cartTotal = groupedCartItems.reduce(
        (acc, { item, quantity }) =>
          acc + parsePrice(item.productPriceSnapshot ?? item.price) * quantity,
        0
      );
      const shipping = cartItems.length > 0 ? 0 : 0;
      const grandTotal = cartTotal + shipping;

      return (
        <section className="cart-page">
          <div className="content-header">
            <h3 className="section-title">Sepetim ({cartItems.length} Ürün)</h3>
            <button type="button" className="add-product-btn" onClick={goToList}>
              Alışverişe Devam Et
            </button>
          </div>

          {cartItems.length === 0 ? (
            <article className="cart-empty-card">
              <h4>Sepetinizde ürün bulunmuyor.</h4>
              <p>Hemen ürünleri keşfet ve avantajlı fiyatlarla sepetini doldur.</p>
              <button type="button" onClick={goToList}>Ürünlere Git</button>
            </article>
          ) : (
            <div className="cart-layout">
              <section className="cart-items">
                {groupedCartItems.map(({ key, item, quantity }) => (
                  <article key={key} className="cart-item">
                    <div className="cart-thumb">
                      {getProductImageUrl(item) ? (
                        <img
                          src={getProductImageUrl(item)}
                          alt={item.productNameSnapshot || item.name || "Ürün"}
                          className="cart-thumb-image"
                        />
                      ) : (
                        <span className="cart-thumb-fallback">Görsel Yok</span>
                      )}
                    </div>
                    <div className="cart-item-info">
                      <h4>{item.productNameSnapshot || item.name || "Ürün"}</h4>
                      <p>{item.description || "Seçtiğiniz ürün sepetinize eklendi."}</p>
                      <div className="cart-qty-control" aria-label="Adet kontrolü">
                        <button type="button" onClick={() => handleCartQuantityChange(key, -1)}>-</button>
                        <span>{quantity}</span>
                        <button type="button" onClick={() => handleCartQuantityChange(key, 1)}>+</button>
                      </div>
                    </div>
                    <strong>{formatPrice(parsePrice(item.productPriceSnapshot ?? item.price) * quantity)}</strong>
                  </article>
                ))}
              </section>

              <aside className="cart-summary">
                <h4>Sipariş Özeti</h4>
                <div><span>Ürünler Toplamı</span><strong>{formatPrice(cartTotal)}</strong></div>
                <div><span>Kargo</span><strong>{shipping === 0 ? "Ücretsiz" : formatPrice(shipping)}</strong></div>
                <div className="cart-summary-total"><span>Genel Toplam</span><strong>{formatPrice(grandTotal)}</strong></div>
                <button type="button" onClick={goToCheckout}>Ödemeye Geç</button>
              </aside>
            </div>
          )}
        </section>
      );
    }

    if (route.page === "checkout") {
      const orderItems = Array.isArray(checkoutOrder?.items)
        ? checkoutOrder.items
        : Array.isArray(checkoutOrder?.orderItems)
          ? checkoutOrder.orderItems
          : [];

      const productCount =
        Number(checkoutOrder?.totalItemCount) ||
        Number(checkoutOrder?.itemCount) ||
        orderItems.length;

      const orderTotal =
        parsePrice(checkoutOrder?.totalPrice) ||
        parsePrice(checkoutOrder?.totalAmount) ||
        parsePrice(checkoutOrder?.orderTotal) ||
        parsePrice(checkoutOrder?.finalAmount) ||
        0;

      const cargoAmount =
        parsePrice(checkoutOrder?.shippingAmount) ||
        parsePrice(checkoutOrder?.cargoAmount) ||
        49.9;

      const cargoDiscount =
        parsePrice(checkoutOrder?.shippingDiscount) ||
        parsePrice(checkoutOrder?.cargoDiscount) ||
        cargoAmount;

      const discountAmount =
        parsePrice(checkoutOrder?.discountAmount) ||
        parsePrice(checkoutOrder?.couponDiscount) ||
        0;

      const payableAmount =
        parsePrice(checkoutOrder?.payableAmount) ||
        parsePrice(checkoutOrder?.finalAmount) ||
        orderTotal + cargoAmount - cargoDiscount - discountAmount;

      const deliveryPhone =
        checkoutOrder?.phoneNumber ||
        checkoutOrder?.deliveryPhone ||
        checkoutOrder?.addressPhone ||
        "-";

      return (
        <section className="checkout-page">
          <button type="button" className="add-product-btn checkout-back-btn" onClick={goToCart}>
            Alışverişe Devam Et
          </button>

          <article className="checkout-address-card">
            <h3>Teslimat Adresi</h3>
            <p>
              {checkoutOrder?.deliveryAddress ||
                checkoutOrder?.address ||
                "-"}
            </p>
            <p className="checkout-address-phone">Telefon: {deliveryPhone}</p>
          </article>

          {checkoutLoading && <p>Ödeme bilgileri yükleniyor...</p>}
          {checkoutError && <p className="form-feedback error">{checkoutError}</p>}

          {!checkoutLoading && !checkoutError && (
            <div className="checkout-layout">
              <section className="checkout-payment-card">
                <div className="checkout-card-head">
                  <h3>Kart ile Öde</h3>
                  <button type="button">Diğer Ödeme Yöntemleri</button>
                </div>

                <article className="saved-card-box">
                  <div>
                    <strong>Axess</strong>
                    <span>557113******63</span>
                  </div>
                  <button type="button">Kartı Değiştir</button>
                </article>

                <p className="checkout-note">Bu kart bilgileri Masterpass güvencesiyle tutulmaktadır.</p>

                <label className="secure-check-row">
                  <input type="checkbox" checked readOnly />
                  <span>3D Secure ile öde</span>
                </label>
              </section>

              <section className="checkout-installment-card">
                <div className="checkout-card-head">
                  <h3>Taksit Seçenekleri</h3>
                  <button type="button">Tüm Taksit Seçenekleri</button>
                </div>

                <div className="installment-list">
                  <label className="installment-row active">
                    <span>
                      <input
                        type="radio"
                        name="installment"
                        checked={selectedInstallment === 1}
                        onChange={() => setSelectedInstallment(1)}
                      />
                      Tek Çekim
                    </span>
                    <strong>{formatPrice(payableAmount)}</strong>
                  </label>
                  <label className="installment-row">
                    <span>
                      <input
                        type="radio"
                        name="installment"
                        checked={selectedInstallment === 3}
                        onChange={() => setSelectedInstallment(3)}
                      />
                      3 Taksit
                    </span>
                    <em>{formatPrice(payableAmount / 3)} x 3</em>
                    <strong>{formatPrice(payableAmount)}</strong>
                  </label>
                  <label className="installment-row">
                    <span>
                      <input
                        type="radio"
                        name="installment"
                        checked={selectedInstallment === 4}
                        onChange={() => setSelectedInstallment(4)}
                      />
                      4 Taksit
                    </span>
                    <em>{formatPrice(payableAmount / 4)} x 4</em>
                    <strong>{formatPrice(payableAmount)}</strong>
                  </label>
                </div>
              </section>

              <aside className="checkout-summary-card">
                <h3>Sipariş Özeti</h3>
                <div><span>Sipariş Tutarı</span><strong>{formatPrice(orderTotal)}</strong></div>
                <div><span>Kargo Tutarı</span><strong>Ücretsiz</strong></div>
                <div><span>İndirim Tutarı</span><strong>{formatPrice(discountAmount)}</strong></div>
                <div className="checkout-total"><span>Ödenecek Tutar</span><strong>{formatPrice(payableAmount)}</strong></div>

                <label className="checkout-agreement">
                  <input
                    type="checkbox"
                    checked={checkoutAgreement}
                    onChange={(e) => setCheckoutAgreement(e.target.checked)}
                  />
                  <span>Ön Bilgilendirme Formu'nu ve Mesafeli Satış Sözleşmesi'ni okudum ve onaylıyorum.</span>
                </label>

                <button
                  type="button"
                  className="checkout-buy-btn"
                  disabled={!checkoutAgreement || paymentLoading}
                  onClick={handleCompletePayment}
                >
                  {paymentLoading ? "İşleniyor..." : "Satın Al"}
                </button>
                {paymentStatusView.status === "PAYMENT_PENDING" && (
                  <p className="form-feedback" style={{ background: "#f4f6ff", border: "1px solid #d9e0ff", color: "#35406a" }}>
                    ⏳ {paymentStatusView.message}
                  </p>
                )}
                {paymentStatusView.status === "PAID" && (
                  <p className="form-feedback success">
                    ✅ {paymentStatusView.message}
                  </p>
                )}
                {paymentStatusView.status === "PAYMENT_FAILED" && (
                  <p className="form-feedback error">
                    ❌ {paymentStatusView.message}
                  </p>
                )}
                {paymentError && <p className="form-feedback error">{paymentError}</p>}
              </aside>
            </div>
          )}
        </section>
      );
    }

    if (route.page === "payment-success") {
      return (
        <section className="payment-success-page">
          <div className="payment-success-card">
            <div className="payment-success-icon" aria-hidden="true">✓</div>
            <h3>Siparişiniz Oluşturuldu</h3>
            <p>Ödemeniz başarıyla alındı. Siparişiniz hazırlanıyor.</p>
            <button type="button" className="add-product-btn" onClick={goToList}>
              Alışverişe Devam Et
            </button>
          </div>
        </section>
      );
    }

    if (route.page === "payment-failed") {
      return (
        <section className="payment-success-page">
          <div className="payment-success-card payment-failed-card">
            <div className="payment-success-icon payment-failed-icon" aria-hidden="true">✕</div>
            <h3>Sipariş Oluşturulamadı!</h3>
            <p>
              {paymentFailureMessage ||
                "Ödeme işlemi tamamlanamadı. Lütfen bilgilerinizi kontrol edip tekrar deneyin."}
            </p>
            <button type="button" className="add-product-btn" onClick={goToCheckout}>
              Ödeme Sayfasına Dön
            </button>
          </div>
        </section>
      );
    }

    return (
      <section>
        {(() => {
          const totalProductPages = Math.max(1, Math.ceil(products.length / PRODUCT_PAGE_SIZE));
          const safeCurrentPage = Math.min(currentProductPage, totalProductPages);
          const startIndex = (safeCurrentPage - 1) * PRODUCT_PAGE_SIZE;
          const pagedProducts = products.slice(startIndex, startIndex + PRODUCT_PAGE_SIZE);

          return (
            <>
        <div className="content-header">
          <h3 className="section-title">Ürün Listesi</h3>
          <button type="button" className="add-product-btn" onClick={goToCreate}>
            Ürün Ekle
          </button>
        </div>

        {productsLoading && <p>Ürünler yükleniyor...</p>}
        {productsError && <p className="form-feedback error">{productsError}</p>}

        {!productsLoading && !productsError && (
          <>
          <div className="product-grid">
            {pagedProducts.map((product) => (
              <article key={product.id} className="product-card">
                <span className="product-badge">Stok: {product.stock}</span>
                {getProductImageUrl(product) ? (
                  <button type="button" className="product-image" onClick={() => goToDetail(product.id)} aria-label={`${product.name} detayına git`}>
                    <img src={getProductImageUrl(product)} alt={product.name} className="product-image-tag" />
                  </button>
                ) : (
                  <button type="button" className="product-image" onClick={() => goToDetail(product.id)} aria-label={`${product.name} detayına git`}>
                    <span className="product-image-fallback">Görsel Yok</span>
                  </button>
                )}
                <h4>{product.name}</h4>
                <p>{formatPrice(product.price)}</p>
                <button type="button" onClick={() => handleAddToCart(product)}>
                  Sepete Ekle
                </button>
              </article>
            ))}
          </div>

          <div className="product-pagination">
            <button
              type="button"
              onClick={() => setCurrentProductPage((prev) => Math.max(1, prev - 1))}
              disabled={safeCurrentPage === 1}
            >
              Önceki
            </button>
            <span>Sayfa {safeCurrentPage} / {totalProductPages}</span>
            <button
              type="button"
              onClick={() => setCurrentProductPage((prev) => Math.min(totalProductPages, prev + 1))}
              disabled={safeCurrentPage === totalProductPages}
            >
              Sonraki
            </button>
          </div>
          </>
        )}
            </>
          );
        })()}
      </section>
    );
  };

  if (!authState.initialized) {
    return null;
  }

  return (
    <div className="home-page">
      <header className="home-header">
        <div className="home-container home-header-top">
          <a href="#" className="brand" aria-label="n11">
            <img src={n11Logo} alt="n11" className="brand-logo" />
          </a>

          <div className="search-box">
            <input type="text" placeholder="Ürün, kategori veya marka ara" />
            <button type="button">Ara</button>
          </div>

          <div className="home-user-actions">
            <button type="button" className="cart-shortcut user-action-item" aria-label="Sepetim" onClick={goToCart}>
              <span className="cart-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none">
                  <path d="M7 7h14l-2 8H9L7 5H3" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"/>
                  <circle cx="10" cy="19" r="1.5" fill="currentColor" />
                  <circle cx="18" cy="19" r="1.5" fill="currentColor" />
                </svg>
              </span>
              <span>Sepetim</span>
              <span className="cart-count-badge">{cartCount}</span>
            </button>

            {authState.authenticated ? (
              <button type="button" className="user-action-item" onClick={handleLogout}>
                Çıkış Yap
              </button>
            ) : (
              <button type="button" className="user-action-item" onClick={handleLogin}>
                Giriş Yap
              </button>
            )}
          </div>
        </div>

        <nav className="home-container category-nav" aria-label="Kategoriler">
          {categories.map((category) => (
            <a key={category.label} href="#" className="category-link">
              <img src={category.icon} alt="" aria-hidden="true" className="category-icon" />
              <span>{category.label}</span>
            </a>
          ))}
          {authState.authenticated && <span className="category-greeting">Merhaba, {authState.userName}</span>}
        </nav>
      </header>

      <main className="home-container home-main">
        {authError && <p style={{ color: "#a83b3b", margin: 0 }}>{authError}</p>}
        {profileSyncError && <p style={{ color: "#a83b3b", margin: 0 }}>{profileSyncError}</p>}
        {route.page !== "checkout" && route.page !== "payment-success" && route.page !== "payment-failed" && (
          <section className="hero-grid">
            <article className="hero-banner">
              <p>n11'e Hoş Geldin</p>
              <h2>Binlerce üründe süper fırsatlar seni bekliyor!</h2>
              <button type="button">Alışverişe Başla</button>
            </article>
            <aside className="mini-cards">
              <div>
                <strong>Kampanyalar</strong>
                <span>%50'ye varan indirimler</span>
              </div>
              <div>
                <strong>Kuponlar</strong>
                <span>Sepette ekstra indirim</span>
              </div>
            </aside>
          </section>
        )}

        {renderPageContent()}
      </main>

      {toast.message && <div className={`toast-warning ${toast.type === "success" ? "toast-success" : ""}`}>{toast.message}</div>}
    </div>
  );
}

export default App;