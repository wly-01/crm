<template><header class="business-header"><div><h1>{{title}}</h1><p>{{description}}</p></div><div class="business-actions"><slot/></div></header></template>
<script setup>defineProps({title:String,description:String})</script>
