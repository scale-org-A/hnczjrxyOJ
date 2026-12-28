<template>
  <Avatar
    v-bind="safeAttrs"
    v-on="$listeners"
  />
</template>

<script>
import Avatar from "vue-avatar";

export default {
  name: "SafeAvatar",
  components: {
    Avatar,
  },
  inheritAttrs: false,
  computed: {
    safeAttrs() {
      const attrs = { ...this.$attrs };
      const username = attrs.username;
      const src = attrs.src;

      attrs.username =
        typeof username === "string" && username.trim().length > 0
          ? username
          : "User";
      attrs.src = typeof src === "string" ? src : "";

      return attrs;
    },
  },
};
</script>
