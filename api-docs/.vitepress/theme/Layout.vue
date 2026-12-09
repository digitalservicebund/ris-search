<script setup lang="ts">
import DefaultTheme from "vitepress/theme-without-fonts";
import FeedbackForm from "./components/FeedbackForm.vue";
import Footer from "./components/Footer.vue";
import SwaggerButton from "./components/SwaggerButton.vue";

const { Layout } = DefaultTheme;
</script>

<template>
  <Layout>
    <template #doc-before>
      <div class="vp-doc">
        <div class="warning custom-block">
          <p class="custom-block-title">This is a trial service.</p>
          <p>
            This API may be subject to changes and improvements as we learn from usage. This means
            that you may use this software and build applications that utilise it. However, as we
            learn from feedback, we may make changes to the software.
          </p>
          <p class="custom-block-title">Licensing and reuse of data</p>
          <p>
            The data is intended to be made available as open data for reuse. An appropriate licence
            defining the legal terms and conditions for using and reusing the data has not yet been
            established. The licence is expected to be determined by 2028.
          </p>
        </div>
      </div>
    </template>
    <template #doc-after>
      <div :class="['vp-doc', $style.feedback]">
        <FeedbackForm />
      </div>
      <div :class="['vp-doc', $style.footer]">
        <Footer />
      </div>
    </template>
  </Layout>
</template>

<style module>
.feedback {
  margin-top: 6rem;
  margin-bottom: 2rem;
}

.footer {
  margin-top: 4rem;
  margin-bottom: 2rem;
}
</style>
